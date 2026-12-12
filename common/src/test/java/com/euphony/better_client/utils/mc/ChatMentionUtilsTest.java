package com.euphony.better_client.utils.mc;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatMentionUtilsTest {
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
}
