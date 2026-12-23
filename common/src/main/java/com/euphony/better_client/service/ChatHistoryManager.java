package com.euphony.better_client.service;

import com.euphony.better_client.mixin.accessor.ChatComponentStateAccessor;
import com.euphony.better_client.mixin.accessor.DelayedMessageDeletionAccessor;
import com.euphony.better_client.utils.JsonUtils;
import com.euphony.better_client.utils.mc.DataUtils;
import com.euphony.better_client.utils.mc.LevelUtils;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.util.Util;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.*;

import static com.euphony.better_client.BetterClient.LOGGER;
import static com.euphony.better_client.BetterClient.config;

public final class ChatHistoryManager {
    private static final int STORE_FORMAT_VERSION = 2;
    private static final int MAX_PERSISTED_SESSIONS = 64;
    private static final Path CHAT_HISTORY_PATH = DataUtils.getDataDir().resolve("chat_history.json");
    private static final Path CHAT_HISTORY_TEMP_PATH = CHAT_HISTORY_PATH.resolveSibling("chat_history.json.tmp");
    private static final Path CHAT_HISTORY_BACKUP_PATH = CHAT_HISTORY_PATH.resolveSibling("chat_history.json.bak");

    private static final Map<String, RuntimeChatState> RUNTIME_STATES = new HashMap<>();
    private static final Object PERSISTENT_STORE_LOCK = new Object();
    private static final Object PERSISTENT_WRITE_LOCK = new Object();

    private static boolean allowVanillaClear;
    private static String activeSessionKey;
    private static HistoryBoundary<GuiMessage> historyBoundary = HistoryBoundary.none();
    private static boolean sessionEnded = true;
    private static PersistentChatStore persistentChatStore;
    private static boolean persistentStoreLoadStarted;
    private static boolean persistentStoreSaveScheduled;
    private static boolean persistentStoreSaveDirty;

    static {
        Runtime.getRuntime().addShutdownHook(
                new Thread(ChatHistoryManager::flushPersistentStore, "better-client-chat-history"));
    }

    private ChatHistoryManager() {
    }

    public static boolean shouldCancelVanillaClear(boolean history) {
        return history && config.enableChatHistoryRetention && !allowVanillaClear;
    }

    public static boolean hasHistoryBoundary() {
        return !historyBoundary.isEmpty();
    }

    public static boolean isInRestoredSpan(GuiMessage message) {
        return historyBoundary.contains(message);
    }

    public static void replaceBoundaryHandle(GuiMessage oldMessage, GuiMessage newMessage) {
        historyBoundary = historyBoundary.replaceHandle(oldMessage, newMessage);
    }

    public static HistoryBoundary<GuiMessage> syncHistoryBoundary(List<GuiMessage> presentMessages) {
        historyBoundary = historyBoundary.retainPresent(presentMessages);
        return historyBoundary;
    }

    public static void saveCurrentSession() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!config.enableChatHistoryRetention || minecraft.level == null) {
            return;
        }

        saveChatState(
                LevelUtils.getCurrentSessionKey(minecraft, minecraft.level),
                LevelUtils.getCurrentSessionName(minecraft, minecraft.level));
    }

    public static void handleDisconnect() {
        saveCurrentSession();
        flushPersistentStore();
        sessionEnded = true;
    }

    public static void preloadPersistentStore() {
        if (!config.enablePersistentChatStorage) {
            return;
        }

        synchronized (PERSISTENT_STORE_LOCK) {
            if (persistentStoreLoadStarted || persistentChatStore != null) {
                return;
            }
            persistentStoreLoadStarted = true;
        }

        Util.ioPool().execute(() -> {
            synchronized (PERSISTENT_STORE_LOCK) {
                if (persistentChatStore == null) {
                    persistentChatStore = loadPersistentStore();
                }
            }
        });
    }

    public static void handleLevelTransition(ClientLevel currentLevel) {
        if (!config.enableChatHistoryRetention) {
            return;
        }

        // Mirror vanilla's session separation: chat lifetime follows the connection, not
        // the level. A level teardown alone (currentLevel == null) is not a session
        // boundary — during an in-connection reconfiguration (e.g. a Velocity backend
        // switch) vanilla stores the chat state and restores it on the next play phase.
        if (currentLevel == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        String sessionKey = LevelUtils.getCurrentSessionKey(minecraft, currentLevel);
        if (!sessionEnded && Objects.equals(sessionKey, activeSessionKey)) {
            return;
        }

        activeSessionKey = sessionKey;
        sessionEnded = false;

        ChatComponent chat = minecraft.gui.hud.getChat();
        clearChat(chat);
        historyBoundary = HistoryBoundary.none();

        RuntimeChatState runtimeState = RUNTIME_STATES.get(sessionKey);
        if (runtimeState != null) {
            restoreRuntimeState(chat, runtimeState);
            return;
        }

        if (config.enablePersistentChatStorage) {
            PersistentChatState persistentState = getPersistentStore().sessions.get(sessionKey);
            if (persistentState != null) {
                restorePersistentState(chat, persistentState);
            }
        }
    }

    private static void saveChatState(String sessionKey, String sessionName) {
        ChatComponent chat = Minecraft.getInstance().gui.hud.getChat();
        ChatComponent.State state = sanitizeState(chat.storeState());
        Instant disconnectTime = Instant.now();
        Map<GuiMessage, ChatMessageStackManager.StackSnapshot> stackSnapshots =
                ChatMessageStackManager.captureSnapshots(((ChatComponentStateAccessor) state).better_client$getMessages());

        RUNTIME_STATES.put(sessionKey, new RuntimeChatState(state, sessionName, disconnectTime, stackSnapshots));

        if (!config.enablePersistentChatStorage) {
            return;
        }

        PersistentChatStore store = getPersistentStore();
        synchronized (PERSISTENT_STORE_LOCK) {
            store.sessions.put(sessionKey, PersistentChatState.from(state, sessionName, disconnectTime));
            evictExcessSessions(store, sessionKey);
        }
        savePersistentStoreAsync();
    }

    private static void restoreRuntimeState(ChatComponent chat, RuntimeChatState runtimeState) {
        ChatComponent.State state = withoutLegacyLines(runtimeState.state());
        if (isStateEmpty(state)) {
            return;
        }

        ChatMessageStackManager.restoreSnapshots(runtimeState.stackSnapshots());
        chat.restoreState(state);
        captureBoundary(
                ((ChatComponentStateAccessor) state).better_client$getMessages(), runtimeState.disconnectTime());
    }

    private static void restorePersistentState(ChatComponent chat, PersistentChatState persistentState) {
        List<DeserializedChatMessage> deserializedMessages = deserializeMessagesWithStack(persistentState.messages);
        List<GuiMessage> rawMessages = deserializedMessages.stream().map(DeserializedChatMessage::message).toList();
        int tickOffset = persistedMessageTickOffset(rawMessages);
        List<GuiMessage> restoredMessages = new ArrayList<>(deserializedMessages.size());
        for (DeserializedChatMessage entry : deserializedMessages) {
            GuiMessage original = entry.message();
            int rebasedAddedTime = Math.max(0, original.addedTime() + tickOffset);
            GuiMessage rebased = new GuiMessage(
                    rebasedAddedTime,
                    original.content(),
                    original.signature(),
                    original.source(),
                    original.tag());
            restoredMessages.add(rebased);
            if (entry.stackCount() > 1) {
                ChatMessageStackManager.restorePersisted(
                        rebased, entry.stackCount(), entry.firstSeenEpochMillis(), entry.lastSeenEpochMillis());
            }
        }
        boolean noHistory = persistentState.recentChat == null || persistentState.recentChat.isEmpty();
        boolean noDeletions =
                persistentState.delayedMessageDeletions == null || persistentState.delayedMessageDeletions.isEmpty();
        if (restoredMessages.isEmpty() && noHistory && noDeletions) {
            return;
        }

        chat.restoreState(new ChatComponent.State(
                restoredMessages,
                persistentState.recentChat == null ? List.of() : List.copyOf(persistentState.recentChat),
                rebaseDelayedDeletions(persistentState.delayedMessageDeletions, tickOffset)));
        captureBoundary(restoredMessages, Instant.ofEpochMilli(persistentState.lastDisconnectEpochMillis));
    }

    private static void captureBoundary(List<GuiMessage> realMessages, Instant disconnectTime) {
        if (realMessages == null || realMessages.isEmpty()) {
            historyBoundary = HistoryBoundary.none();
            return;
        }
        historyBoundary = HistoryBoundary.restore(realMessages, disconnectTime);
    }

    private static boolean isStateEmpty(ChatComponent.State state) {
        ChatComponentStateAccessor accessor = (ChatComponentStateAccessor) state;
        List<ChatComponent.DelayedMessageDeletion> deletions = accessor.better_client$getDelayedMessageDeletions();
        return accessor.better_client$getMessages().isEmpty()
                && accessor.better_client$getHistory().isEmpty()
                && (deletions == null || deletions.isEmpty());
    }

    private static ChatComponent.State sanitizeState(ChatComponent.State state) {
        return withoutLegacyLines(state);
    }

    private static ChatComponent.State withoutLegacyLines(ChatComponent.State state) {
        ChatComponentStateAccessor accessor = (ChatComponentStateAccessor) state;
        List<GuiMessage> filteredMessages =
                HistoryBoundary.omitLegacyLines(accessor.better_client$getMessages(), ChatHistoryManager::plainText);
        List<ChatComponent.DelayedMessageDeletion> deletions = accessor.better_client$getDelayedMessageDeletions();
        return new ChatComponent.State(
                filteredMessages,
                List.copyOf(accessor.better_client$getHistory()),
                deletions == null ? List.of() : List.copyOf(deletions));
    }

    private static String plainText(GuiMessage message) {
        if (message == null || message.content() == null) {
            return null;
        }
        return message.content().getString();
    }

    private static int persistedMessageTickOffset(List<GuiMessage> messages) {
        int currentGuiTicks = Minecraft.getInstance().gui.hud.getGuiTicks();
        if (messages == null || messages.isEmpty()) {
            return 0;
        }

        int newestAddedTime = messages.stream().mapToInt(GuiMessage::addedTime).max().orElse(currentGuiTicks);
        return currentGuiTicks - newestAddedTime;
    }

    private static List<ChatComponent.DelayedMessageDeletion> rebaseDelayedDeletions(
            List<PersistentDelayedDeletion> storedDeletions, int tickOffset) {
        if (storedDeletions == null || storedDeletions.isEmpty()) {
            return List.of();
        }

        List<ChatComponent.DelayedMessageDeletion> restored = new ArrayList<>();
        for (PersistentDelayedDeletion storedDeletion : storedDeletions) {
            if (storedDeletion == null) {
                continue;
            }

            MessageSignature signature = decodeSignature(storedDeletion.signature);
            if (signature == null) {
                continue;
            }

            restored.add(DelayedMessageDeletionAccessor.better_client$create(
                    signature, Math.max(0, storedDeletion.deletableAfter + tickOffset)));
        }

        return List.copyOf(restored);
    }

    private static void clearChat(ChatComponent chat) {
        allowVanillaClear = true;
        try {
            chat.clearMessages(true);
        } finally {
            allowVanillaClear = false;
        }
    }

    private static PersistentChatStore getPersistentStore() {
        synchronized (PERSISTENT_STORE_LOCK) {
            if (persistentChatStore != null) {
                return persistentChatStore;
            }

            persistentChatStore = loadPersistentStore();
            persistentStoreLoadStarted = true;
            return persistentChatStore;
        }
    }

    private static PersistentChatStore loadPersistentStore() {
        restoreBackupIfLiveMissing();
        return readPersistentStore(true);
    }

    private static PersistentChatStore readPersistentStore(boolean restoreBackupOnFailure) {
        if (Files.notExists(CHAT_HISTORY_PATH)) {
            return new PersistentChatStore();
        }

        JsonObject root;
        try (Reader reader = Files.newBufferedReader(CHAT_HISTORY_PATH, StandardCharsets.UTF_8)) {
            root = JsonUtils.GSON.fromJson(reader, JsonObject.class);
        } catch (IOException | JsonParseException e) {
            LOGGER.error("[BetterClient] Failed to load chat history data, quarantining it", e);
            return recoverUnreadableStore(restoreBackupOnFailure);
        }

        if (root == null || getAsInt(root, "version", 0) != STORE_FORMAT_VERSION) {
            LOGGER.warn("[BetterClient] Quarantining chat history data with unsupported format");
            return recoverUnreadableStore(restoreBackupOnFailure);
        }

        PersistentChatStore store = deserializeStore(root);
        evictExcessSessions(store, null);
        return store;
    }

    private static void evictExcessSessions(PersistentChatStore store, String protectedSessionKey) {
        if (store == null) {
            return;
        }

        while (store.sessions.size() > MAX_PERSISTED_SESSIONS) {
            String oldestKey = null;
            long oldestDisconnect = Long.MAX_VALUE;
            for (Map.Entry<String, PersistentChatState> entry : store.sessions.entrySet()) {
                if (entry.getKey().equals(protectedSessionKey)) {
                    continue;
                }

                PersistentChatState state = entry.getValue();
                long disconnectTime = state == null ? Long.MIN_VALUE : state.lastDisconnectEpochMillis;
                if (oldestKey == null || disconnectTime < oldestDisconnect) {
                    oldestDisconnect = disconnectTime;
                    oldestKey = entry.getKey();
                }
            }

            if (oldestKey == null) {
                return;
            }

            store.sessions.remove(oldestKey);
        }
    }

    private static PersistentChatStore recoverUnreadableStore(boolean restoreBackupOnFailure) {
        quarantineUnreadableStore(restoreBackupOnFailure);
        if (!restoreBackupOnFailure || Files.notExists(CHAT_HISTORY_PATH)) {
            return new PersistentChatStore();
        }

        return readPersistentStore(false);
    }

    private static void restoreBackupIfLiveMissing() {
        if (Files.exists(CHAT_HISTORY_PATH) || Files.notExists(CHAT_HISTORY_BACKUP_PATH)) {
            return;
        }

        try {
            moveSameDirectory(CHAT_HISTORY_BACKUP_PATH, CHAT_HISTORY_PATH);
            LOGGER.warn("[BetterClient] Restored chat history from backup");
        } catch (IOException e) {
            LOGGER.error("[BetterClient] Failed to restore chat history backup", e);
        }
    }

    private static void quarantineUnreadableStore(boolean restoreBackup) {
        try {
            if (Files.exists(CHAT_HISTORY_PATH)) {
                Path corruptPath = corruptStorePath();
                moveSameDirectory(CHAT_HISTORY_PATH, corruptPath);
                LOGGER.warn("[BetterClient] Moved unreadable chat history to {}", corruptPath.getFileName());
            }

            if (restoreBackup && Files.exists(CHAT_HISTORY_BACKUP_PATH) && Files.notExists(CHAT_HISTORY_PATH)) {
                moveSameDirectory(CHAT_HISTORY_BACKUP_PATH, CHAT_HISTORY_PATH);
            }
        } catch (IOException e) {
            LOGGER.error("[BetterClient] Failed to quarantine unreadable chat history file", e);
        }
    }

    private static Path corruptStorePath() {
        long millis = System.currentTimeMillis();
        Path candidate = CHAT_HISTORY_PATH.resolveSibling("chat_history.corrupt-" + millis + ".json");
        int extra = 1;
        while (Files.exists(candidate)) {
            candidate = CHAT_HISTORY_PATH.resolveSibling("chat_history.corrupt-" + millis + "-" + extra + ".json");
            extra++;
        }
        return candidate;
    }

    private static void savePersistentStoreAsync() {
        synchronized (PERSISTENT_STORE_LOCK) {
            persistentStoreSaveDirty = true;
            if (persistentStoreSaveScheduled) {
                return;
            }
            persistentStoreSaveScheduled = true;
        }

        Util.ioPool().execute(() -> {
            while (true) {
                synchronized (PERSISTENT_STORE_LOCK) {
                    if (!persistentStoreSaveDirty || persistentChatStore == null) {
                        persistentStoreSaveScheduled = false;
                        return;
                    }
                }

                flushPersistentStore();
            }
        });
    }

    // Snapshot under PERSISTENT_STORE_LOCK while serializing writes with PERSISTENT_WRITE_LOCK
    // so an older async snapshot cannot overwrite a newer flush and readers are not blocked on disk I/O.
    private static void flushPersistentStore() {
        synchronized (PERSISTENT_WRITE_LOCK) {
            PersistentChatStore snapshot;
            synchronized (PERSISTENT_STORE_LOCK) {
                if (persistentChatStore == null) {
                    return;
                }

                snapshot = copyStore(persistentChatStore);
                persistentStoreSaveDirty = false;
            }
            writePersistentStore(snapshot);
        }
    }

    private static void writePersistentStore(PersistentChatStore store) {
        try {
            Path basePath = CHAT_HISTORY_PATH.getParent();
            if (basePath != null && Files.notExists(basePath)) {
                Files.createDirectories(basePath);
            }

            Files.writeString(
                    CHAT_HISTORY_TEMP_PATH,
                    JsonUtils.GSON.toJson(serializeStore(store)),
                    StandardCharsets.UTF_8);
            if (Files.exists(CHAT_HISTORY_PATH)) {
                Files.deleteIfExists(CHAT_HISTORY_BACKUP_PATH);
                moveSameDirectory(CHAT_HISTORY_PATH, CHAT_HISTORY_BACKUP_PATH);
            }

            moveSameDirectory(CHAT_HISTORY_TEMP_PATH, CHAT_HISTORY_PATH);
            Files.deleteIfExists(CHAT_HISTORY_BACKUP_PATH);
        } catch (IOException e) {
            LOGGER.error("[BetterClient] Failed to save chat history data", e);
        }
    }

    // Same-directory rename is the atomic step. ATOMIC_MOVE is not implemented on every file system.
    private static void moveSameDirectory(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target);
        }
    }

    private static PersistentChatStore copyStore(PersistentChatStore store) {
        PersistentChatStore copy = new PersistentChatStore();
        if (store == null) {
            return copy;
        }

        for (Map.Entry<String, PersistentChatState> entry : store.sessions.entrySet()) {
            copy.sessions.put(entry.getKey(), copyState(entry.getValue()));
        }
        return copy;
    }

    private static PersistentChatState copyState(PersistentChatState state) {
        PersistentChatState copy = new PersistentChatState();
        copy.sessionName = state.sessionName;
        copy.lastDisconnectEpochMillis = state.lastDisconnectEpochMillis;
        copy.messages = copyMessages(state.messages);
        copy.recentChat = state.recentChat == null ? null : new ArrayList<>(state.recentChat);
        copy.delayedMessageDeletions = copyDelayedDeletions(state.delayedMessageDeletions);
        return copy;
    }

    private static List<PersistentDelayedDeletion> copyDelayedDeletions(List<PersistentDelayedDeletion> deletions) {
        if (deletions == null) {
            return null;
        }

        List<PersistentDelayedDeletion> copy = new ArrayList<>(deletions.size());
        for (PersistentDelayedDeletion deletion : deletions) {
            if (deletion == null) {
                continue;
            }

            PersistentDelayedDeletion copied = new PersistentDelayedDeletion();
            copied.signature = deletion.signature == null ? null : deletion.signature.deepCopy();
            copied.deletableAfter = deletion.deletableAfter;
            copy.add(copied);
        }
        return copy;
    }

    private static List<PersistentChatMessage> copyMessages(List<PersistentChatMessage> messages) {
        if (messages == null) {
            return null;
        }

        List<PersistentChatMessage> copy = new ArrayList<>(messages.size());
        for (PersistentChatMessage message : messages) {
            PersistentChatMessage copiedMessage = new PersistentChatMessage();
            copiedMessage.addedTime = message.addedTime;
            copiedMessage.content = message.content == null ? null : message.content.deepCopy();
            copiedMessage.signature = message.signature == null ? null : message.signature.deepCopy();
            copiedMessage.source = message.source;
            copiedMessage.tag = copyTag(message.tag);
            copiedMessage.stackCount = message.stackCount;
            copiedMessage.firstSeenEpochMillis = message.firstSeenEpochMillis;
            copiedMessage.lastSeenEpochMillis = message.lastSeenEpochMillis;
            copy.add(copiedMessage);
        }
        return copy;
    }

    private static PersistentGuiMessageTag copyTag(PersistentGuiMessageTag tag) {
        if (tag == null) {
            return null;
        }

        PersistentGuiMessageTag copy = new PersistentGuiMessageTag();
        copy.indicatorColor = tag.indicatorColor;
        copy.icon = tag.icon;
        copy.text = tag.text == null ? null : tag.text.deepCopy();
        copy.logTag = tag.logTag;
        return copy;
    }

    private record RuntimeChatState(
            ChatComponent.State state,
            String sessionName,
            Instant disconnectTime,
            Map<GuiMessage, ChatMessageStackManager.StackSnapshot> stackSnapshots) {
    }

    private record DeserializedChatMessage(
            GuiMessage message, int stackCount, long firstSeenEpochMillis, long lastSeenEpochMillis) {
    }

    private static final class PersistentChatStore {
        private final Map<String, PersistentChatState> sessions = new LinkedHashMap<>();
    }

    private static final class PersistentChatState {
        private String sessionName;
        private long lastDisconnectEpochMillis;
        private List<PersistentChatMessage> messages;
        private List<String> recentChat;
        private List<PersistentDelayedDeletion> delayedMessageDeletions;

        private static PersistentChatState from(ChatComponent.State state, String sessionName, Instant disconnectTime) {
            ChatComponentStateAccessor accessor = (ChatComponentStateAccessor) state;
            PersistentChatState persistentState = new PersistentChatState();
            persistentState.sessionName = sessionName;
            persistentState.lastDisconnectEpochMillis = disconnectTime.toEpochMilli();
            persistentState.messages =
                    new ArrayList<>(accessor.better_client$getMessages().size());
            for (GuiMessage guiMessage : accessor.better_client$getMessages()) {
                PersistentChatMessage serialized = serializeMessage(guiMessage);
                if (serialized != null) {
                    persistentState.messages.add(serialized);
                }
            }
            persistentState.recentChat = new ArrayList<>(accessor.better_client$getHistory());
            persistentState.delayedMessageDeletions = new ArrayList<>();
            List<ChatComponent.DelayedMessageDeletion> deletions = accessor.better_client$getDelayedMessageDeletions();
            if (deletions != null) {
                for (ChatComponent.DelayedMessageDeletion deletion : deletions) {
                    if (deletion == null) {
                        continue;
                    }

                    DelayedMessageDeletionAccessor delayed = (DelayedMessageDeletionAccessor) (Object) deletion;
                    PersistentDelayedDeletion stored = new PersistentDelayedDeletion();
                    stored.signature = encodeSignature(delayed.better_client$getSignature());
                    stored.deletableAfter = delayed.better_client$getDeletableAfter();
                    persistentState.delayedMessageDeletions.add(stored);
                }
            }
            return persistentState;
        }
    }

    private static final class PersistentDelayedDeletion {
        private JsonElement signature;
        private int deletableAfter;
    }

    private static final class PersistentChatMessage {
        private int addedTime;
        private JsonElement content;
        private JsonElement signature;
        private String source;
        private PersistentGuiMessageTag tag;
        private int stackCount = 1;
        private long firstSeenEpochMillis;
        private long lastSeenEpochMillis;
    }

    private static final class PersistentGuiMessageTag {
        private int indicatorColor;
        private String icon;
        private JsonElement text;
        private String logTag;
    }

    private static PersistentChatStore deserializeStore(JsonObject root) {
        PersistentChatStore store = new PersistentChatStore();
        if (root == null || !root.has("sessions") || !root.get("sessions").isJsonObject()) {
            return store;
        }

        JsonObject sessions = root.getAsJsonObject("sessions");
        for (Map.Entry<String, JsonElement> entry : sessions.entrySet()) {
            if (!entry.getValue().isJsonObject()) {
                continue;
            }

            PersistentChatState state = deserializeState(entry.getValue().getAsJsonObject());
            store.sessions.put(entry.getKey(), state);
        }

        return store;
    }

    private static PersistentChatState deserializeState(JsonObject json) {
        PersistentChatState state = new PersistentChatState();
        state.sessionName = getAsString(json, "sessionName", "Unknown");
        state.lastDisconnectEpochMillis = getAsLong(json, "lastDisconnectEpochMillis", 0L);
        state.messages = deserializeMessages(json.get("messages"));
        state.recentChat = deserializeStringList(json.get("recentChat"));
        state.delayedMessageDeletions = deserializeDelayedDeletions(json.get("delayedMessageDeletions"));
        return state;
    }

    private static JsonObject serializeStore(PersistentChatStore store) {
        JsonObject root = new JsonObject();
        root.addProperty("version", STORE_FORMAT_VERSION);
        JsonObject sessions = new JsonObject();
        for (Map.Entry<String, PersistentChatState> entry : store.sessions.entrySet()) {
            sessions.add(entry.getKey(), serializeState(entry.getValue()));
        }
        root.add("sessions", sessions);
        return root;
    }

    private static JsonObject serializeState(PersistentChatState state) {
        JsonObject json = new JsonObject();
        json.addProperty("sessionName", state.sessionName);
        json.addProperty("lastDisconnectEpochMillis", state.lastDisconnectEpochMillis);
        json.add("messages", serializeMessages(state.messages));
        json.add("recentChat", serializeStringList(state.recentChat));
        if (state.delayedMessageDeletions != null && !state.delayedMessageDeletions.isEmpty()) {
            json.add("delayedMessageDeletions", serializeDelayedDeletions(state.delayedMessageDeletions));
        }
        return json;
    }

    private static JsonArray serializeDelayedDeletions(List<PersistentDelayedDeletion> deletions) {
        JsonArray array = new JsonArray();
        if (deletions == null) {
            return array;
        }

        for (PersistentDelayedDeletion deletion : deletions) {
            if (deletion == null) {
                continue;
            }

            JsonObject json = new JsonObject();
            json.add("signature", deletion.signature == null ? JsonNull.INSTANCE : deletion.signature);
            json.addProperty("deletableAfter", deletion.deletableAfter);
            array.add(json);
        }
        return array;
    }

    private static List<PersistentDelayedDeletion> deserializeDelayedDeletions(JsonElement element) {
        List<PersistentDelayedDeletion> deletions = new ArrayList<>();
        if (element == null || element.isJsonNull() || !element.isJsonArray()) {
            return deletions;
        }

        for (JsonElement entry : element.getAsJsonArray()) {
            if (!entry.isJsonObject()) {
                continue;
            }

            JsonObject json = entry.getAsJsonObject();
            PersistentDelayedDeletion deletion = new PersistentDelayedDeletion();
            deletion.signature = json.has("signature") ? json.get("signature") : JsonNull.INSTANCE;
            deletion.deletableAfter = getAsInt(json, "deletableAfter", 0);
            deletions.add(deletion);
        }
        return deletions;
    }

    private static JsonArray serializeMessages(List<PersistentChatMessage> messages) {
        JsonArray array = new JsonArray();
        if (messages == null) {
            return array;
        }

        for (PersistentChatMessage message : messages) {
            JsonObject json = new JsonObject();
            json.addProperty("addedTime", message.addedTime);
            json.add("content", message.content == null ? JsonNull.INSTANCE : message.content);
            json.add("signature", message.signature == null ? JsonNull.INSTANCE : message.signature);
            if (message.source != null) {
                json.addProperty("source", message.source);
            }
            json.add("tag", serializePersistentTag(message.tag));
            if (message.stackCount > 1) {
                json.addProperty("stackCount", message.stackCount);
                if (message.firstSeenEpochMillis > 0L) {
                    json.addProperty("firstSeenEpochMillis", message.firstSeenEpochMillis);
                }
                if (message.lastSeenEpochMillis > 0L) {
                    json.addProperty("lastSeenEpochMillis", message.lastSeenEpochMillis);
                }
            }
            array.add(json);
        }

        return array;
    }

    private static List<PersistentChatMessage> deserializeMessages(JsonElement element) {
        List<PersistentChatMessage> messages = new ArrayList<>();
        if (element == null || !element.isJsonArray()) {
            return messages;
        }

        for (JsonElement entry : element.getAsJsonArray()) {
            if (!entry.isJsonObject()) {
                continue;
            }

            JsonObject json = entry.getAsJsonObject();
            PersistentChatMessage message = new PersistentChatMessage();
            message.addedTime = getAsInt(json, "addedTime", 0);
            message.content = json.has("content") ? json.get("content") : JsonNull.INSTANCE;
            message.signature = json.has("signature") ? json.get("signature") : JsonNull.INSTANCE;
            message.source = getAsNullableString(json, "source");
            message.tag = deserializeTag(json.get("tag"));
            message.stackCount = Math.max(1, getAsInt(json, "stackCount", 1));
            message.firstSeenEpochMillis = Math.max(0L, getAsLong(json, "firstSeenEpochMillis", 0L));
            message.lastSeenEpochMillis = Math.max(0L, getAsLong(json, "lastSeenEpochMillis", 0L));
            messages.add(message);
        }

        return messages;
    }

    private static PersistentGuiMessageTag deserializeTag(JsonElement element) {
        if (element == null || element.isJsonNull() || !element.isJsonObject()) {
            return null;
        }

        JsonObject json = element.getAsJsonObject();
        PersistentGuiMessageTag tag = new PersistentGuiMessageTag();
        tag.indicatorColor = getAsInt(json, "indicatorColor", 0);
        tag.icon = getAsNullableString(json, "icon");
        tag.text = json.has("text") ? json.get("text") : JsonNull.INSTANCE;
        tag.logTag = getAsNullableString(json, "logTag");
        return tag;
    }

    private static JsonArray serializeStringList(List<String> values) {
        JsonArray array = new JsonArray();
        if (values == null) {
            return array;
        }

        for (String value : values) {
            array.add(value);
        }
        return array;
    }

    private static List<String> deserializeStringList(JsonElement element) {
        List<String> values = new ArrayList<>();
        if (element == null || !element.isJsonArray()) {
            return values;
        }

        for (JsonElement entry : element.getAsJsonArray()) {
            if (entry.isJsonPrimitive() && entry.getAsJsonPrimitive().isString()) {
                values.add(entry.getAsString());
            }
        }

        return values;
    }

    private static PersistentChatMessage serializeMessage(GuiMessage guiMessage) {
        if (guiMessage == null) {
            return null;
        }

        if (HistoryBoundary.isLegacyLine(plainText(guiMessage))) {
            return null;
        }

        PersistentChatMessage message = new PersistentChatMessage();
        message.addedTime = guiMessage.addedTime();
        Component content = guiMessage.content();

        message.content = encodeComponent(content);
        message.signature = encodeSignature(guiMessage.signature());
        message.source = guiMessage.source().name();
        message.tag = serializeTag(guiMessage.tag());
        MessageStacker.StackEntry<?> stackEntry = ChatMessageStackManager.getEntry(guiMessage);
        if (stackEntry != null && stackEntry.count() > 1) {
            message.stackCount = stackEntry.count();
            if (stackEntry.firstSeen() != null && !Instant.EPOCH.equals(stackEntry.firstSeen())) {
                message.firstSeenEpochMillis = stackEntry.firstSeen().toEpochMilli();
            }
            if (stackEntry.lastSeen() != null && !Instant.EPOCH.equals(stackEntry.lastSeen())) {
                message.lastSeenEpochMillis = stackEntry.lastSeen().toEpochMilli();
            }
        }
        return message;
    }

    private static PersistentGuiMessageTag serializeTag(GuiMessageTag tag) {
        if (tag == null) {
            return null;
        }

        PersistentGuiMessageTag serialized = new PersistentGuiMessageTag();
        serialized.indicatorColor = tag.indicatorColor();
        GuiMessageTag.Icon icon = tag.icon();
        serialized.icon = icon == null ? null : icon.name();
        Component text = tag.text();
        serialized.text = text == null ? JsonNull.INSTANCE : encodeComponent(text);
        serialized.logTag = tag.logTag();
        return serialized;
    }

    private static GuiMessageTag deserializeTag(PersistentGuiMessageTag tag) {
        if (tag == null) {
            return null;
        }

        try {
            GuiMessageTag.Icon icon = deserializeIcon(tag.icon);
            Component text = decodeComponent(tag.text);
            return new GuiMessageTag(tag.indicatorColor, icon, text, tag.logTag);
        } catch (RuntimeException e) {
            LOGGER.error("[BetterClient] Failed to deserialize chat tag", e);
        }

        return null;
    }

    private static GuiMessageTag.Icon deserializeIcon(String iconName) {
        if (iconName == null || iconName.isBlank()) {
            return null;
        }

        try {
            return GuiMessageTag.Icon.valueOf(iconName);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static List<DeserializedChatMessage> deserializeMessagesWithStack(List<PersistentChatMessage> storedMessages) {
        List<DeserializedChatMessage> messages = new ArrayList<>();
        if (storedMessages == null) {
            return messages;
        }

        for (PersistentChatMessage storedMessage : storedMessages) {
            GuiMessage message = deserializeMessage(storedMessage);
            if (message != null) {
                messages.add(new DeserializedChatMessage(
                        message,
                        storedMessage.stackCount,
                        storedMessage.firstSeenEpochMillis,
                        storedMessage.lastSeenEpochMillis));
            }
        }

        return HistoryBoundary.omitLegacyLines(messages, entry -> plainText(entry.message()));
    }

    private static GuiMessage deserializeMessage(PersistentChatMessage storedMessage) {
        Component content = decodeComponent(storedMessage.content);
        if (content == null) {
            return null;
        }

        return new GuiMessage(
                storedMessage.addedTime,
                content,
                decodeSignature(storedMessage.signature),
                deserializeSource(storedMessage),
                deserializeTag(storedMessage.tag));
    }

    private static GuiMessageSource deserializeSource(PersistentChatMessage storedMessage) {
        String sourceName = storedMessage.source;
        if (sourceName != null && !sourceName.isBlank()) {
            try {
                return GuiMessageSource.valueOf(sourceName);
            } catch (IllegalArgumentException ignored) {
                return fallbackSource(storedMessage.signature);
            }
        }

        return fallbackSource(storedMessage.signature);
    }

    private static GuiMessageSource fallbackSource(JsonElement signature) {
        return signature != null && !signature.isJsonNull() ? GuiMessageSource.PLAYER : GuiMessageSource.SYSTEM_CLIENT;
    }

    private static JsonElement encodeComponent(Component component) {
        if (component == null) {
            return JsonNull.INSTANCE;
        }

        return ComponentSerialization.CODEC
                .encodeStart(JsonOps.INSTANCE, component)
                .resultOrPartial(error -> LOGGER.error("[BetterClient] Failed to encode chat component: {}", error))
                .orElse(JsonNull.INSTANCE);
    }

    private static Component decodeComponent(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return null;
        }

        return ComponentSerialization.CODEC
                .parse(JsonOps.INSTANCE, element)
                .resultOrPartial(error -> LOGGER.error("[BetterClient] Failed to decode chat component: {}", error))
                .orElse(null);
    }

    private static JsonElement encodeSignature(MessageSignature signature) {
        if (signature == null) {
            return JsonNull.INSTANCE;
        }

        JsonObject json = new JsonObject();
        json.addProperty("bytes", Base64.getEncoder().encodeToString(signature.bytes()));
        return json;
    }

    private static MessageSignature decodeSignature(JsonElement element) {
        if (element == null || element.isJsonNull() || !element.isJsonObject()) {
            return null;
        }

        JsonObject json = element.getAsJsonObject();
        String bytes = getAsNullableString(json, "bytes");
        if (bytes == null || bytes.isBlank()) {
            return null;
        }

        try {
            return new MessageSignature(Base64.getDecoder().decode(bytes));
        } catch (IllegalArgumentException | IllegalStateException e) {
            LOGGER.error("[BetterClient] Failed to decode chat signature", e);
            return null;
        }
    }

    private static JsonElement serializePersistentTag(PersistentGuiMessageTag tag) {
        if (tag == null) {
            return JsonNull.INSTANCE;
        }

        JsonObject json = new JsonObject();
        json.addProperty("indicatorColor", tag.indicatorColor);
        if (tag.icon != null) {
            json.addProperty("icon", tag.icon);
        }
        json.add("text", tag.text == null ? JsonNull.INSTANCE : tag.text);
        if (tag.logTag != null) {
            json.addProperty("logTag", tag.logTag);
        }
        return json;
    }

    private static String getAsString(JsonObject json, String key, String fallback) {
        String value = getAsNullableString(json, key);
        return value == null ? fallback : value;
    }

    private static String getAsNullableString(JsonObject json, String key) {
        if (json == null || !json.has(key) || json.get(key).isJsonNull()) {
            return null;
        }

        JsonElement value = json.get(key);
        return value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() ? value.getAsString() : null;
    }

    private static long getAsLong(JsonObject json, String key, long fallback) {
        if (json == null || !json.has(key) || !json.get(key).isJsonPrimitive()) {
            return fallback;
        }

        try {
            return json.get(key).getAsLong();
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static int getAsInt(JsonObject json, String key, int fallback) {
        if (json == null || !json.has(key) || !json.get(key).isJsonPrimitive()) {
            return fallback;
        }

        try {
            return json.get(key).getAsInt();
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }
}
