package com.euphony.better_client.service;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TradingHudSessionTest {
    @Test
    void requestCooldownThrottlesSameEntityWithinWindowAndRecoversOnTickRollback() {
        TradingHudSession session = new TradingHudSession(() -> 1_000L);

        assertTrue(session.shouldRequestOffers(42, 100));
        assertTrue(session.isLastRequestedEntity(42));
        assertFalse(session.shouldRequestOffers(42, 100));
        assertFalse(session.shouldRequestOffers(42, 104));
        assertTrue(session.shouldRequestOffers(42, 105));

        // Switching to a different entity bypasses the cooldown immediately.
        assertTrue(session.shouldRequestOffers(99, 106));
        assertTrue(session.isLastRequestedEntity(99));

        // If player.tickCount rolls back (e.g. respawn), cooldown does not lock out requests.
        assertTrue(session.shouldRequestOffers(99, 0));

        session.clearRequestCooldown();
        assertFalse(session.isLastRequestedEntity(99));
        assertTrue(session.shouldRequestOffers(99, 0));
    }

    @Test
    void vanillaMerchantScreenIsSuppressedOnlyForHudRequestsAndCompletesMatchingOffersOnce() {
        AtomicLong now = new AtomicLong(1_000L);
        TradingHudSession session = new TradingHudSession(now::get);

        // No pending request: never suppress a vanilla merchant screen.
        assertFalse(session.handleOpenScreen(true, 1));
        assertFalse(session.completeHudOffers(1));

        // Pending HUD request: suppress vanilla merchant screen and match its offers packet once.
        session.recordHudRequest();
        assertTrue(session.handleOpenScreen(true, 7));
        assertFalse(session.completeHudOffers(8));
        assertTrue(session.completeHudOffers(7));
        assertFalse(session.completeHudOffers(7));
    }

    @Test
    void customNonVanillaMerchantScreensAreNeverSuppressedEvenWhenHudRequestIsPending() {
        AtomicLong now = new AtomicLong(1_000L);
        TradingHudSession session = new TradingHudSession(now::get);

        // A pending HUD request for a villager must never suppress a non-vanilla screen (e.g. Goblin Trader or Chest).
        session.recordHudRequest();
        assertFalse(session.handleOpenScreen(false, 12));
        assertEquals(1, session.pendingCount());

        // The pending HUD request remains queued so the villager's vanilla reply is still suppressed.
        assertTrue(session.handleOpenScreen(true, 13));
        assertEquals(0, session.pendingCount());
        assertTrue(session.completeHudOffers(13));
    }

    @Test
    void nonVanillaScreenDiscardsLeadingPlayerMarkerWithoutAffectingQueuedHudRequest() {
        AtomicLong now = new AtomicLong(1_000L);
        TradingHudSession session = new TradingHudSession(now::get);

        session.recordPlayerInteraction();
        session.recordHudRequest();

        // Player click opened a non-merchant menu (e.g. Auto Trader); discard the player marker only.
        assertFalse(session.handleOpenScreen(false, 20));
        assertEquals(1, session.pendingCount());

        // Subsequent HUD merchant screen still suppresses properly.
        assertTrue(session.handleOpenScreen(true, 21));
        assertTrue(session.completeHudOffers(21));
    }

    @Test
    void fifoOrderingMatchesHudAndPlayerInteractionsInSendOrder() {
        AtomicLong now = new AtomicLong(1_000L);
        TradingHudSession session = new TradingHudSession(now::get);

        session.recordHudRequest();
        session.recordPlayerInteraction();

        assertTrue(session.handleOpenScreen(true, 30));
        assertTrue(session.completeHudOffers(30));

        assertFalse(session.handleOpenScreen(true, 31));
        assertFalse(session.completeHudOffers(31));

        // Reverse order: player click first, HUD probe second.
        session.recordPlayerInteraction();
        session.recordHudRequest();

        assertFalse(session.handleOpenScreen(true, 32));
        assertTrue(session.handleOpenScreen(true, 33));
        assertTrue(session.completeHudOffers(33));
    }

    @Test
    void staleRetirementRetainsLoneHudRequestButEvictsExpiredEntryWhenNewerOrPlayer() {
        AtomicLong now = new AtomicLong(1_000L);
        TradingHudSession session = new TradingHudSession(now::get);

        // Lone HUD request stays queued past normal timeout so a late reply after looking away is still suppressed.
        session.recordHudRequest();
        now.addAndGet(TradingHudSession.REQUEST_TIMEOUT_MS + 5_000L);
        assertTrue(session.handleOpenScreen(true, 40));
        assertTrue(session.completeHudOffers(40));

        // Permanently unanswered lone HUD request expires after the hard cap so a future screen is not swallowed.
        session.recordHudRequest();
        now.addAndGet(TradingHudSession.LONE_HUD_TIMEOUT_MS + 1L);
        assertFalse(session.handleOpenScreen(true, 45));
        assertFalse(session.completeHudOffers(45));

        // Expired HUD request followed by a fresh player click is retired so the player's screen stays open.
        session.recordHudRequest();
        now.addAndGet(TradingHudSession.REQUEST_TIMEOUT_MS + 1L);
        session.recordPlayerInteraction();
        assertEquals(1, session.pendingCount());
        assertFalse(session.handleOpenScreen(true, 41));

        // Exact timeout boundary (elapsed == REQUEST_TIMEOUT_MS) is NOT expired yet.
        session.recordHudRequest();
        now.addAndGet(TradingHudSession.REQUEST_TIMEOUT_MS);
        session.recordPlayerInteraction();
        assertEquals(2, session.pendingCount());
        assertTrue(session.handleOpenScreen(true, 42));
        assertFalse(session.handleOpenScreen(true, 43));

        // Expired lone player marker is retired so a later HUD probe is not misclassified as a player click.
        session.recordPlayerInteraction();
        now.addAndGet(TradingHudSession.REQUEST_TIMEOUT_MS + 1L);
        session.recordHudRequest();
        assertEquals(1, session.pendingCount());
        assertTrue(session.handleOpenScreen(true, 44));
    }

    @Test
    void realMerchantScreenClearsStaleUnclaimedHudContainerId() {
        AtomicLong now = new AtomicLong(1_000L);
        TradingHudSession session = new TradingHudSession(now::get);

        // HUD screen suppressed with containerId=5, but server never sent an offers packet (e.g. empty offers).
        session.recordHudRequest();
        assertTrue(session.handleOpenScreen(true, 5));

        // Later a real player screen opens and happens to reuse containerId=5.
        session.recordPlayerInteraction();
        assertFalse(session.handleOpenScreen(true, 5));

        // Its offers packet must NOT be cancelled by the stale HUD container ID.
        assertFalse(session.completeHudOffers(5));

        // Opening a non-merchant screen also clears any unclaimed HUD container ID.
        session.recordHudRequest();
        assertTrue(session.handleOpenScreen(true, 6));
        assertFalse(session.handleOpenScreen(false, 7));
        assertFalse(session.completeHudOffers(6));
    }

    @Test
    void resetClearsQueueContainerIdWindowFlagAndCooldown() {
        TradingHudSession session = new TradingHudSession(() -> 1_000L);

        assertTrue(session.shouldRequestOffers(7, 10));
        session.setWindowOpen(true);
        session.recordHudRequest();
        assertTrue(session.handleOpenScreen(true, 9));

        session.reset();

        assertFalse(session.isWindowOpen());
        assertFalse(session.completeHudOffers(9));
        assertFalse(session.isLastRequestedEntity(7));
        assertEquals(0, session.pendingCount());
        assertTrue(session.shouldRequestOffers(7, 10));
    }
}
