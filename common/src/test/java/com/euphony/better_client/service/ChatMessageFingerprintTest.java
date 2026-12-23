package com.euphony.better_client.service;

import com.euphony.better_client.client.events.BeautifiedChatEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatMessageFingerprintTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void equivalentTextAndStyleAcrossDifferentSiblingSplitsMatch() {
        Component a = Component.literal("You cannot break blocks here").withStyle(ChatFormatting.RED);
        Component b = Component.empty()
                .withStyle(ChatFormatting.RED)
                .append(Component.literal("You cannot "))
                .append(Component.literal("break blocks here"));

        ChatMessageFingerprint.Analysis fa = ChatMessageFingerprint.analyze(a, null);
        ChatMessageFingerprint.Analysis fb = ChatMessageFingerprint.analyze(b, null);

        assertTrue(fa.stackable());
        assertTrue(fb.stackable());
        assertEquals(fa.fingerprint(), fb.fingerprint());
    }

    @Test
    void differencesInStyleClickHoverOrTagPreventMatching() {
        Component base = Component.literal("[Teleport]").withStyle(ChatFormatting.GREEN);
        Component diffColor = Component.literal("[Teleport]").withStyle(ChatFormatting.YELLOW);
        Component clickA = base.copy()
                .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tp Alice")));
        Component clickB = base.copy()
                .withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tp Bob")));
        Component hoverA = base.copy()
                .withStyle(s -> s.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Sharpness V"))));
        Component hoverB = base.copy()
                .withStyle(s -> s.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Smite V"))));

        assertNotEquals(
                ChatMessageFingerprint.analyze(base, null).fingerprint(),
                ChatMessageFingerprint.analyze(diffColor, null).fingerprint());
        assertNotEquals(
                ChatMessageFingerprint.analyze(clickA, null).fingerprint(),
                ChatMessageFingerprint.analyze(clickB, null).fingerprint());
        assertNotEquals(
                ChatMessageFingerprint.analyze(hoverA, null).fingerprint(),
                ChatMessageFingerprint.analyze(hoverB, null).fingerprint());
        assertNotEquals(
                ChatMessageFingerprint.analyze(base, GuiMessageTag.chatNotSecure()).fingerprint(),
                ChatMessageFingerprint.analyze(base, null).fingerprint());
    }

    @Test
    void betterClientOwnTimestampsAreStrippedStructurally() {
        ZonedDateTime t1 = ZonedDateTime.of(2026, 12, 23, 15, 30, 1, 0, ZoneOffset.UTC);
        ZonedDateTime t2 = ZonedDateTime.of(2026, 12, 23, 15, 30, 12, 0, ZoneOffset.UTC);

        Component body = Component.literal("<Steve> hello");
        Component wrapped1 = Component.empty()
                .append(BeautifiedChatEvent.createTimestampComponent(t1, 0xAAAAAA))
                .append(body);
        Component wrapped2 = Component.empty()
                .append(BeautifiedChatEvent.createTimestampComponent(t2, 0xAAAAAA))
                .append(body);

        assertEquals(
                ChatMessageFingerprint.analyze(wrapped1, null).fingerprint(),
                ChatMessageFingerprint.analyze(wrapped2, null).fingerprint());
    }

    @Test
    void externalTimestampsAcrossSiblingsAreStrippedWhilePreservingBodyStyle() {
        Component ext1 = Component.empty()
                .append(Component.literal("[15:30:01] ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("AutoSave complete")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/status"))));
        Component ext2 = Component.literal("[15:35:01] ")
                .withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal("AutoSave complete")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/status"))));
        Component diffBodyClick = Component.literal("[15:35:01] ")
                .withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal("AutoSave complete")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/other"))));

        assertEquals(
                ChatMessageFingerprint.analyze(ext1, null).fingerprint(),
                ChatMessageFingerprint.analyze(ext2, null).fingerprint());
        assertNotEquals(
                ChatMessageFingerprint.analyze(ext1, null).fingerprint(),
                ChatMessageFingerprint.analyze(diffBodyClick, null).fingerprint());
    }

    @Test
    void dividersAndBlankMessagesAreNotStackableEvenWithTimestamps() {
        Component blank = Component.literal("   ");
        Component divider = Component.literal("[15:30:01] ----------------").withStyle(ChatFormatting.GRAY);

        assertFalse(ChatMessageFingerprint.analyze(blank, null).stackable());
        assertFalse(ChatMessageFingerprint.analyze(divider, null).stackable());
    }

    @Test
    void synthesizeDisplayLeavesOriginalUntouchedUpdatesOwnTimestampHoverAndIsolatesCounterStyle() {
        ZonedDateTime t2 = ZonedDateTime.of(2026, 12, 23, 15, 30, 12, 0, ZoneOffset.UTC);
        Component originalTimestamp = BeautifiedChatEvent.createTimestampComponent(t2, 0xAAAAAA);
        Component original = Component.empty()
                .append(originalTimestamp)
                .append(Component.literal("<Steve> hi")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.RED).withStrikethrough(true)));
        String originalBefore = original.getString();
        HoverEvent originalHoverBefore = originalTimestamp.getStyle().getHoverEvent();

        Component rangeTooltip = Component.literal("15:30:01 - 15:30:12\n3 times (2026/12/23)");
        Component display = ChatMessageFingerprint.synthesizeDisplay(original, "\u00A77(x3)", rangeTooltip);

        assertEquals(originalBefore, original.getString());
        assertEquals(originalHoverBefore, original.getSiblings().get(0).getStyle().getHoverEvent());
        assertEquals("[15:30:12] <Steve> hi (x3)", display.getString());

        Component displayTs = display.getSiblings().get(0).getSiblings().get(0);
        assertEquals(
                new HoverEvent(HoverEvent.Action.SHOW_TEXT, rangeTooltip),
                displayTs.getStyle().getHoverEvent());

        Component separator = display.getSiblings().get(1);
        assertEquals(" ", separator.getString());
        assertEquals(Style.EMPTY, separator.getStyle());

        Component badge = display.getSiblings().get(2);
        assertEquals("(x3)", badge.getString());
        assertFalse(badge.getSiblings().get(0).getStyle().isStrikethrough());
        assertEquals(
                new HoverEvent(HoverEvent.Action.SHOW_TEXT, rangeTooltip),
                badge.getStyle().getHoverEvent());
        assertNull(badge.getStyle().getClickEvent());
    }

    @Test
    void midMessageTimestampIsNotStrippedAndFormatOnlyCounterDoesNotAddTrailingSpace() {
        ZonedDateTime t1 = ZonedDateTime.of(2026, 12, 23, 15, 30, 1, 0, ZoneOffset.UTC);
        ZonedDateTime t2 = ZonedDateTime.of(2026, 12, 23, 15, 30, 12, 0, ZoneOffset.UTC);

        Component mid1 = Component.literal("log: ").append(BeautifiedChatEvent.createTimestampComponent(t1, 0xAAAAAA));
        Component mid2 = Component.literal("log: ").append(BeautifiedChatEvent.createTimestampComponent(t2, 0xAAAAAA));
        assertNotEquals(
                ChatMessageFingerprint.analyze(mid1, null).fingerprint(),
                ChatMessageFingerprint.analyze(mid2, null).fingerprint());

        Component body = Component.literal("hi");
        assertEquals("hi", ChatMessageFingerprint.synthesizeDisplay(body, "\u00A77", Component.literal("2 times")).getString());
    }
}
