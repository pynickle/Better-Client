package com.euphony.better_client.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.LongSupplier;

/**
 * Pure state machine coordinating Trading HUD request throttling, FIFO matching of HUD vs. player
 * merchant interactions, and suppression of HUD-triggered {@code MenuType.MERCHANT} screens and
 * their accompanying offers packets.
 */
public final class TradingHudSession {
    public static final int REQUEST_COOLDOWN_TICKS = 5;
    public static final long REQUEST_TIMEOUT_MS = 3000L;
    public static final long LONE_HUD_TIMEOUT_MS = 10_000L;

    private final LongSupplier clockMs;
    private final Deque<PendingInteraction> pendingInteractions = new ArrayDeque<>();
    private OptionalInt hudContainerId = OptionalInt.empty();
    private boolean windowOpen;
    private int lastRequestedEntityId = Integer.MIN_VALUE;
    private int lastRequestTick = Integer.MIN_VALUE;

    public TradingHudSession() {
        this(System::currentTimeMillis);
    }

    public TradingHudSession(LongSupplier clockMs) {
        this.clockMs = Objects.requireNonNull(clockMs, "clockMs");
    }

    public boolean shouldRequestOffers(int entityId, int currentTick) {
        if (entityId == lastRequestedEntityId && lastRequestTick != Integer.MIN_VALUE) {
            int elapsedTicks = currentTick - lastRequestTick;
            if (elapsedTicks >= 0 && elapsedTicks < REQUEST_COOLDOWN_TICKS) {
                return false;
            }
        }

        lastRequestedEntityId = entityId;
        lastRequestTick = currentTick;
        return true;
    }

    public boolean isLastRequestedEntity(int entityId) {
        return entityId == lastRequestedEntityId;
    }

    public void clearRequestCooldown() {
        lastRequestedEntityId = Integer.MIN_VALUE;
        lastRequestTick = Integer.MIN_VALUE;
    }

    public void recordHudRequest() {
        trackPendingInteraction(true, clockMs.getAsLong());
    }

    public void recordPlayerInteraction() {
        trackPendingInteraction(false, clockMs.getAsLong());
    }

    /**
     * Handles an incoming {@code ClientboundOpenScreenPacket}. Only vanilla
     * {@code MenuType.MERCHANT} screens can ever be claimed and suppressed for the HUD; custom
     * menu types (such as modded trader screens or container blocks) are never suppressed.
     *
     * @return true if this screen answers a HUD request and must be cancelled and closed
     */
    public boolean handleOpenScreen(boolean vanillaMerchantMenu, int containerId) {
        if (vanillaMerchantMenu) {
            return claimHudScreen(containerId);
        }

        discardPlayerInteractionForOtherScreen();
        return false;
    }

    /**
     * Matches an incoming {@code MenuType.MERCHANT} screen with the oldest pending interaction,
     * since the server answers interactions in send order.
     */
    public boolean claimHudScreen(int containerId) {
        retireStaleInteractions(clockMs.getAsLong());
        PendingInteraction interaction = pendingInteractions.pollFirst();
        if (interaction == null || !interaction.hudRequest()) {
            // A real merchant screen has opened; any previously unclaimed HUD container ID is now obsolete.
            hudContainerId = OptionalInt.empty();
            return false;
        }

        hudContainerId = OptionalInt.of(containerId);
        return true;
    }

    /** Drops a leading player marker whose click opened some other menu, such as an auto trader. */
    public void discardPlayerInteractionForOtherScreen() {
        retireStaleInteractions(clockMs.getAsLong());
        hudContainerId = OptionalInt.empty();
        PendingInteraction interaction = pendingInteractions.peekFirst();
        if (interaction != null && !interaction.hudRequest()) {
            pendingInteractions.pollFirst();
        }
    }

    /** Returns true if the offers belong to a screen suppressed by {@link #claimHudScreen(int)}. */
    public boolean completeHudOffers(int containerId) {
        if (hudContainerId.isEmpty() || hudContainerId.getAsInt() != containerId) {
            return false;
        }

        hudContainerId = OptionalInt.empty();
        return true;
    }

    public boolean isWindowOpen() {
        return windowOpen;
    }

    public void setWindowOpen(boolean windowOpen) {
        this.windowOpen = windowOpen;
    }

    public void resetPendingInteractions() {
        pendingInteractions.clear();
        hudContainerId = OptionalInt.empty();
        windowOpen = false;
    }

    public void reset() {
        resetPendingInteractions();
        clearRequestCooldown();
    }

    int pendingCount() {
        return pendingInteractions.size();
    }

    private void trackPendingInteraction(boolean hudRequest, long now) {
        pendingInteractions.addLast(new PendingInteraction(hudRequest, now));
        retireStaleInteractions(now);
    }

    /**
     * Drops a lost reply once a newer interaction is waiting, drops player markers that never
     * produced a merchant screen, and expires an orphaned lone HUD request only after a generous
     * hard cap so late replies after looking away are still suppressed without permanently
     * poisoning future merchant screens.
     */
    private void retireStaleInteractions(long now) {
        while (pendingInteractions.size() > 1 && isExpired(pendingInteractions.peekFirst(), now, REQUEST_TIMEOUT_MS)) {
            pendingInteractions.pollFirst();
        }

        while (!pendingInteractions.isEmpty()) {
            PendingInteraction head = pendingInteractions.peekFirst();
            long timeoutMs = head.hudRequest() ? LONE_HUD_TIMEOUT_MS : REQUEST_TIMEOUT_MS;
            if (!isExpired(head, now, timeoutMs)) {
                break;
            }
            pendingInteractions.pollFirst();
        }
    }

    private static boolean isExpired(PendingInteraction interaction, long now, long timeoutMs) {
        return now - interaction.sentAtMs() > timeoutMs;
    }

    private record PendingInteraction(boolean hudRequest, long sentAtMs) {}
}
