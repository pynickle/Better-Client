package com.euphony.better_client.service;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.euphony.better_client.BetterClient.config;

/**
 * Coordinates side metadata, display-line synthesis, and lifecycle hooks for message stacking.
 */
public final class ChatMessageStackManager {
    private static final int PRUNE_SLACK = 16;
    private static final DateTimeFormatter FULL_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss", Locale.ROOT);

    private static final MessageStacker<GuiMessage, MessageSignature> STACKER = new MessageStacker<>();

    private ChatMessageStackManager() {
    }

    public static MessageStacker.MatchResult<GuiMessage, MessageSignature> onIncomingMessage(
            GuiMessage incoming, List<GuiMessage> existingNewestFirst) {
        if (!config.isMessageStackingEnabled() || incoming == null) {
            return null;
        }
        ChatMessageFingerprint.Analysis analysis =
                ChatMessageFingerprint.analyze(incoming.content(), incoming.source(), incoming.tag());
        return STACKER.recordIncoming(
                incoming,
                analysis.fingerprint(),
                analysis.stackable(),
                incoming.signature(),
                Instant.now(),
                existingNewestFirst,
                ChatHistoryManager::isInRestoredSpan,
                config.messageStackLookbackWindow,
                config.messageStackMaxTimeWindowSeconds);
    }

    public static Component displayContent(GuiMessage message) {
        if (message == null) {
            return null;
        }
        if (!config.isMessageStackingEnabled()) {
            return message.content();
        }
        MessageStacker.StackEntry<MessageSignature> entry = STACKER.getEntry(message);
        if (entry == null || entry.count() <= 1) {
            return message.content();
        }
        ZoneId zone = ZoneId.systemDefault();
        String legacyCounter = MessageStacker.formatCounterLegacy(
                config.messageStackCounterTemplate, entry.count(), entry.firstSeen(), entry.lastSeen(), zone);
        Component tooltip = buildRangeTooltip(entry, zone);
        return ChatMessageFingerprint.synthesizeDisplay(message.content(), legacyCounter, tooltip);
    }

    public static MessageStacker.StackEntry<MessageSignature> getEntry(GuiMessage message) {
        return STACKER.getEntry(message);
    }

    public static boolean containsSignature(GuiMessage message, MessageSignature signature) {
        return STACKER.containsSignature(message, signature);
    }

    public static MessageStacker.DeletionResult<MessageSignature> handleSignatureDeletion(
            GuiMessage message, MessageSignature signature) {
        return STACKER.handleSignatureDeletion(message, signature);
    }

    public static void replaceHandle(GuiMessage oldMessage, GuiMessage newMessage) {
        STACKER.replaceHandle(oldMessage, newMessage);
    }

    public static void remove(GuiMessage message) {
        STACKER.remove(message);
    }

    public static void pruneIfNeeded(List<GuiMessage> presentMessages) {
        int presentSize = presentMessages == null ? 0 : presentMessages.size();
        if (STACKER.size() > presentSize + PRUNE_SLACK) {
            STACKER.pruneMissing(presentMessages);
        }
    }

    public static void clear() {
        STACKER.clear();
    }

    public static Map<GuiMessage, StackSnapshot> captureSnapshots(List<GuiMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return Map.of();
        }
        IdentityHashMap<GuiMessage, StackSnapshot> snapshots = new IdentityHashMap<>();
        for (GuiMessage message : messages) {
            MessageStacker.StackEntry<MessageSignature> entry = STACKER.getEntry(message);
            if (entry != null && entry.count() > 1) {
                snapshots.put(message, new StackSnapshot(entry));
            }
        }
        return snapshots;
    }

    public static void restoreSnapshots(Map<GuiMessage, StackSnapshot> snapshots) {
        if (snapshots == null || snapshots.isEmpty()) {
            return;
        }
        for (Map.Entry<GuiMessage, StackSnapshot> item : snapshots.entrySet()) {
            if (item.getKey() != null && item.getValue() != null) {
                STACKER.restoreEntry(item.getKey(), item.getValue().entry());
            }
        }
    }

    public static void restorePersisted(
            GuiMessage message, int count, long firstSeenEpochMillis, long lastSeenEpochMillis) {
        if (message == null || count <= 1) {
            return;
        }
        Instant first = firstSeenEpochMillis > 0 ? Instant.ofEpochMilli(firstSeenEpochMillis) : Instant.EPOCH;
        Instant last = lastSeenEpochMillis > 0 ? Instant.ofEpochMilli(lastSeenEpochMillis) : first;
        STACKER.restoreEntry(message, count, first, last, message.signature());
    }

    public static void refreshVisibleChat() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.gui != null) {
            minecraft.gui.hud.getChat().rescaleChat();
        }
    }

    private static Component buildRangeTooltip(MessageStacker.StackEntry<MessageSignature> entry, ZoneId zone) {
        if (entry.firstSeen() == null || Instant.EPOCH.equals(entry.firstSeen())) {
            return Component.translatable("text.better_client.message_stacking.tooltip.count_only", entry.count());
        }
        ZonedDateTime first = entry.firstSeen().atZone(zone);
        Instant effectiveLast = entry.lastSeen() == null || Instant.EPOCH.equals(entry.lastSeen())
                ? entry.firstSeen()
                : entry.lastSeen();
        ZonedDateTime last = effectiveLast.atZone(zone);
        return Component.translatable(
                "text.better_client.message_stacking.tooltip.range",
                entry.count(),
                FULL_DATE_TIME_FORMATTER.format(first),
                FULL_DATE_TIME_FORMATTER.format(last),
                "UTC" + last.getOffset());
    }

    public record StackSnapshot(MessageStacker.StackEntry<MessageSignature> entry) {
    }
}
