package com.euphony.better_client.utils.mc;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatMentionUtilsTest {
    private static final int MENTION_COLOR = 0x55FFFF;

    private record StyledSegment(String text, Style style) {
    }

    private static List<StyledSegment> collectSegments(Component component) {
        List<StyledSegment> segments = new ArrayList<>();
        component.visitUnbounded(
                (style, text) -> {
                    segments.add(new StyledSegment(text, style));
                    return Optional.empty();
                },
                Style.EMPTY);
        return segments;
    }

    @Test
    void unavailableWithoutActiveConnection() {
        assertFalse(ChatMentionUtils.isAvailableInSession(false, false, 0));
        assertFalse(ChatMentionUtils.isAvailableInSession(false, true, 2));
    }

    @Test
    void unavailableInUnpublishedSoloSingleplayer() {
        assertFalse(ChatMentionUtils.isAvailableInSession(true, false, 1));
    }

    @Test
    void availableOnMultiplayerAndPublishedLanHostSessions() {
        assertTrue(ChatMentionUtils.isAvailableInSession(true, true, 1));
        assertTrue(ChatMentionUtils.isAvailableInSession(true, true, 2));
    }

    @Test
    void availableWhenLocalSessionHasMultipleOnlinePlayers() {
        assertTrue(ChatMentionUtils.isAvailableInSession(true, false, 2));
    }

    @Test
    void leadingMentionDoesNotLeakColorToFollowingText() {
        Component colored = ChatMentionUtils.colorMentions(Component.literal("@Player2 hello world"), MENTION_COLOR);
        List<StyledSegment> segments = collectSegments(colored);

        assertEquals(2, segments.size());
        assertEquals("@Player2", segments.get(0).text());
        assertEquals(TextColor.fromRgb(MENTION_COLOR), segments.get(0).style().getColor());
        assertEquals(" hello world", segments.get(1).text());
        assertNull(segments.get(1).style().getColor());
    }

    @Test
    void leadingMentionDoesNotLeakColorToExistingSiblings() {
        Component original = Component.literal("@Player2")
                .withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN).withBold(true))
                .append(Component.literal(" trailing"));

        Component colored = ChatMentionUtils.colorMentions(original, MENTION_COLOR);
        List<StyledSegment> segments = collectSegments(colored);

        assertEquals(2, segments.size());
        assertEquals("@Player2", segments.get(0).text());
        assertEquals(TextColor.fromRgb(MENTION_COLOR), segments.get(0).style().getColor());
        assertTrue(segments.get(0).style().isBold());

        assertEquals(" trailing", segments.get(1).text());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GREEN), segments.get(1).style().getColor());
        assertTrue(segments.get(1).style().isBold());
    }

    @Test
    void multipleMentionsOnlyColorMatchedPlayerNames() {
        Component original = Component.literal("hi @Player1 and @Player2!").withStyle(ChatFormatting.YELLOW);
        Component colored = ChatMentionUtils.colorMentions(original, MENTION_COLOR);
        List<StyledSegment> segments = collectSegments(colored);

        assertEquals(5, segments.size());
        assertEquals("hi ", segments.get(0).text());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.YELLOW), segments.get(0).style().getColor());
        assertEquals("@Player1", segments.get(1).text());
        assertEquals(TextColor.fromRgb(MENTION_COLOR), segments.get(1).style().getColor());
        assertEquals(" and ", segments.get(2).text());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.YELLOW), segments.get(2).style().getColor());
        assertEquals("@Player2", segments.get(3).text());
        assertEquals(TextColor.fromRgb(MENTION_COLOR), segments.get(3).style().getColor());
        assertEquals("!", segments.get(4).text());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.YELLOW), segments.get(4).style().getColor());
    }
}
