package com.euphony.better_client.service;

import com.euphony.better_client.client.events.BeautifiedChatEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.ObjectContents;
import net.minecraft.network.chat.contents.objects.PlayerSprite;
import net.minecraft.world.item.component.ResolvableProfile;
import org.junit.jupiter.api.Test;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatMessageFingerprintTest {
    @Test
    void equivalentTextAndStyleAcrossDifferentSiblingSplitsMatch() {
        Component a = Component.literal("You cannot break blocks here").withStyle(ChatFormatting.RED);
        Component b = Component.empty()
                .withStyle(ChatFormatting.RED)
                .append(Component.literal("You cannot "))
                .append(Component.literal("break blocks here"));

        ChatMessageFingerprint.Analysis fa =
                ChatMessageFingerprint.analyze(a, GuiMessageSource.SYSTEM_SERVER, null);
        ChatMessageFingerprint.Analysis fb =
                ChatMessageFingerprint.analyze(b, GuiMessageSource.SYSTEM_SERVER, null);

        assertTrue(fa.stackable());
        assertTrue(fb.stackable());
        assertEquals(fa.fingerprint(), fb.fingerprint());
    }

    @Test
    void differencesInStyleClickHoverSpriteSourceOrTagPreventMatching() {
        Component base = Component.literal("[Teleport]").withStyle(ChatFormatting.GREEN);
        Component diffColor = Component.literal("[Teleport]").withStyle(ChatFormatting.YELLOW);
        Component clickA = base.copy().withStyle(s -> s.withClickEvent(new ClickEvent.RunCommand("/tp Alice")));
        Component clickB = base.copy().withStyle(s -> s.withClickEvent(new ClickEvent.RunCommand("/tp Bob")));
        Component hoverA = base.copy().withStyle(s -> s.withHoverEvent(new HoverEvent.ShowText(Component.literal("Sharpness V"))));
        Component hoverB = base.copy().withStyle(s -> s.withHoverEvent(new HoverEvent.ShowText(Component.literal("Smite V"))));

        Component spriteA = MutableComponent.create(
                        new ObjectContents(new PlayerSprite(ResolvableProfile.createUnresolved("Steve"), true), Optional.empty()))
                .append(Component.literal(" hi"));
        Component spriteB = MutableComponent.create(
                        new ObjectContents(new PlayerSprite(ResolvableProfile.createUnresolved("Alex"), true), Optional.empty()))
                .append(Component.literal(" hi"));

        assertNotEquals(
                ChatMessageFingerprint.analyze(base, GuiMessageSource.SYSTEM_SERVER, null).fingerprint(),
                ChatMessageFingerprint.analyze(diffColor, GuiMessageSource.SYSTEM_SERVER, null).fingerprint());
        assertNotEquals(
                ChatMessageFingerprint.analyze(clickA, GuiMessageSource.SYSTEM_SERVER, null).fingerprint(),
                ChatMessageFingerprint.analyze(clickB, GuiMessageSource.SYSTEM_SERVER, null).fingerprint());
        assertNotEquals(
                ChatMessageFingerprint.analyze(hoverA, GuiMessageSource.SYSTEM_SERVER, null).fingerprint(),
                ChatMessageFingerprint.analyze(hoverB, GuiMessageSource.SYSTEM_SERVER, null).fingerprint());
        assertNotEquals(
                ChatMessageFingerprint.analyze(spriteA, GuiMessageSource.PLAYER, null).fingerprint(),
                ChatMessageFingerprint.analyze(spriteB, GuiMessageSource.PLAYER, null).fingerprint());
        assertNotEquals(
                ChatMessageFingerprint.analyze(base, GuiMessageSource.PLAYER, null).fingerprint(),
                ChatMessageFingerprint.analyze(base, GuiMessageSource.SYSTEM_SERVER, null).fingerprint());
        assertNotEquals(
                ChatMessageFingerprint.analyze(base, GuiMessageSource.PLAYER, GuiMessageTag.chatNotSecure()).fingerprint(),
                ChatMessageFingerprint.analyze(base, GuiMessageSource.PLAYER, null).fingerprint());
    }

    @Test
    void betterClientOwnTimestampsAreStrippedStructurallyEvenUnderChatHeadsWrapper() {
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
                ChatMessageFingerprint.analyze(wrapped1, GuiMessageSource.PLAYER, null).fingerprint(),
                ChatMessageFingerprint.analyze(wrapped2, GuiMessageSource.PLAYER, null).fingerprint());

        // Simulate Chat Heads BEFORE_LINE prepending a PlayerSprite + space in front of Better Client's timestamp wrapper
        Component head = MutableComponent.create(
                new ObjectContents(new PlayerSprite(ResolvableProfile.createUnresolved("Steve"), true), Optional.empty()));
        Component withHead1 = Component.empty().append(head).append(" ").append(wrapped1);
        Component withHead2 = Component.empty().append(head).append(" ").append(wrapped2);

        assertEquals(
                ChatMessageFingerprint.analyze(withHead1, GuiMessageSource.PLAYER, null).fingerprint(),
                ChatMessageFingerprint.analyze(withHead2, GuiMessageSource.PLAYER, null).fingerprint());
    }

    @Test
    void externalTimestampsAcrossSiblingsAreStrippedWhilePreservingBodyStyle() {
        Component ext1 = Component.empty()
                .append(Component.literal("[15:30:01] ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("AutoSave complete")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)
                                .withClickEvent(new ClickEvent.RunCommand("/status"))));
        Component ext2 = Component.literal("[15:35:01] ")
                .withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal("AutoSave complete")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)
                                .withClickEvent(new ClickEvent.RunCommand("/status"))));
        Component diffBodyClick = Component.literal("[15:35:01] ")
                .withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal("AutoSave complete")
                        .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)
                                .withClickEvent(new ClickEvent.RunCommand("/other"))));

        assertEquals(
                ChatMessageFingerprint.analyze(ext1, GuiMessageSource.SYSTEM_SERVER, null).fingerprint(),
                ChatMessageFingerprint.analyze(ext2, GuiMessageSource.SYSTEM_SERVER, null).fingerprint());
        assertNotEquals(
                ChatMessageFingerprint.analyze(ext1, GuiMessageSource.SYSTEM_SERVER, null).fingerprint(),
                ChatMessageFingerprint.analyze(diffBodyClick, GuiMessageSource.SYSTEM_SERVER, null).fingerprint());
    }

    @Test
    void dividersAndBlankMessagesAreNotStackableEvenWithTimestamps() {
        Component blank = Component.literal("   ");
        Component divider = Component.literal("[15:30:01] ----------------").withStyle(ChatFormatting.GRAY);

        assertFalse(ChatMessageFingerprint.analyze(blank, GuiMessageSource.SYSTEM_SERVER, null).stackable());
        assertFalse(ChatMessageFingerprint.analyze(divider, GuiMessageSource.SYSTEM_SERVER, null).stackable());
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

        // Original component was not mutated
        assertEquals(originalBefore, original.getString());
        assertEquals(originalHoverBefore, original.getSiblings().get(0).getStyle().getHoverEvent());

        // Display contains original text + space + counter
        assertEquals("[15:30:12] <Steve> hi (x3)", display.getString());

        // Display copy's own timestamp sibling carries the updated range hover
        Component displayTs = display.getSiblings().get(0).getSiblings().get(0);
        assertEquals(new HoverEvent.ShowText(rangeTooltip), displayTs.getStyle().getHoverEvent());

        // Separator space has empty style (no strikethrough/color leak)
        Component separator = display.getSiblings().get(1);
        assertEquals(" ", separator.getString());
        assertEquals(Style.EMPTY, separator.getStyle());

        // Counter badge has its own hover and no strikethrough inherited from original
        Component badge = display.getSiblings().get(2);
        assertEquals("(x3)", badge.getString());
        assertFalse(badge.getSiblings().get(0).getStyle().isStrikethrough());
        assertEquals(new HoverEvent.ShowText(rangeTooltip), badge.getStyle().getHoverEvent());
        assertNull(badge.getStyle().getClickEvent());
    }

    @Test
    void midMessageTimestampIsNotStrippedAndFormatOnlyCounterDoesNotAddTrailingSpace() {
        ZonedDateTime t1 = ZonedDateTime.of(2026, 12, 23, 15, 30, 1, 0, ZoneOffset.UTC);
        ZonedDateTime t2 = ZonedDateTime.of(2026, 12, 23, 15, 30, 12, 0, ZoneOffset.UTC);

        Component mid1 = Component.literal("log: ").append(BeautifiedChatEvent.createTimestampComponent(t1, 0xAAAAAA));
        Component mid2 = Component.literal("log: ").append(BeautifiedChatEvent.createTimestampComponent(t2, 0xAAAAAA));
        assertNotEquals(
                ChatMessageFingerprint.analyze(mid1, GuiMessageSource.SYSTEM_SERVER, null).fingerprint(),
                ChatMessageFingerprint.analyze(mid2, GuiMessageSource.SYSTEM_SERVER, null).fingerprint());

        Component body = Component.literal("hi");
        assertEquals(
                "hi",
                ChatMessageFingerprint.synthesizeDisplay(body, "\u00A77", Component.literal("2 times")).getString());
    }
}
