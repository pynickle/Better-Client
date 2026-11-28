package com.euphony.better_client.client.events;

import com.euphony.better_client.utils.data.MerchantInfo;
import com.euphony.better_client.utils.mc.TradingUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;

import java.util.ArrayDeque;
import java.util.Deque;

import static com.euphony.better_client.BetterClient.config;

public class TradingHudEvent {
    private static final int REQUEST_COOLDOWN_TICKS = 5;
    private static final long REQUEST_TIMEOUT_MS = 3000;
    private static boolean isWindowOpen = false;
    private static final Deque<PendingInteraction> pendingInteractions = new ArrayDeque<>();
    private static int hudContainerId = Integer.MIN_VALUE;
    private static int lastRequestedEntityId = Integer.MIN_VALUE;
    private static int lastRequestTick = Integer.MIN_VALUE;

    public static void clientLevelPost(ClientLevel clientLevel) {
        if (!config.enableTradingHud) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;

        if (minecraft.gui.screen() != null || player == null) {
            return;
        }

        if (!config.enableTradingHudWhileSneaking && player.isShiftKeyDown()) {
            clearMerchantInfo();
            return;
        }

        Entity tradableEntity = TradingUtils.getCrosshairTradableEntity(minecraft, isWindowOpen);
        handleTradableEntity(tradableEntity, player);
    }

    private static void handleTradableEntity(Entity entity, LocalPlayer player) {
        MerchantInfo merchantInfo = MerchantInfo.getInstance();

        if (entity != null) {
            if (merchantInfo.isSameEntity(entity.getId())) {
                return;
            }

            if (shouldRequestOffers(entity, player)) {
                merchantInfo.reset();
                merchantInfo.setLastEntityId(entity.getId());
                sendInteractionPacket(entity, player);
            } else if (entity.getId() == lastRequestedEntityId) {
                merchantInfo.setLastEntityId(entity.getId());
            }
        } else {
            merchantInfo.setLastEntityId(null);
        }
    }

    private static void clearMerchantInfo() {
        MerchantInfo.getInstance().reset();
        lastRequestedEntityId = Integer.MIN_VALUE;
        lastRequestTick = Integer.MIN_VALUE;
    }

    private static boolean shouldRequestOffers(Entity entity, LocalPlayer player) {
        int currentTick = player.tickCount;
        int entityId = entity.getId();
        if (entityId == lastRequestedEntityId && currentTick - lastRequestTick < REQUEST_COOLDOWN_TICKS) {
            return false;
        }

        lastRequestedEntityId = entityId;
        lastRequestTick = currentTick;
        return true;
    }

    private static void sendInteractionPacket(Entity entity, LocalPlayer player) {
        ServerboundInteractPacket packet = new ServerboundInteractPacket(
                entity.getId(), InteractionHand.MAIN_HAND, entity.position(), player.isShiftKeyDown());
        track(true);
        player.connection.send(packet);
    }

    /** Records a player-initiated merchant block interaction so its screen is not mistaken for a HUD request. */
    public static void markMerchantBlockInteraction() {
        track(false);
    }

    private static void track(boolean hudRequest) {
        expirePendingInteractions();
        pendingInteractions.addLast(new PendingInteraction(hudRequest, System.currentTimeMillis()));
    }

    private static void expirePendingInteractions() {
        long now = System.currentTimeMillis();
        pendingInteractions.removeIf(interaction -> now - interaction.sentAtMs() > REQUEST_TIMEOUT_MS);
    }

    /**
     * Matches an incoming merchant screen with the oldest pending interaction, since the server answers them in the
     * order they were sent. Returns true if the screen answers a HUD request and must be suppressed.
     */
    public static boolean claimHudScreen(int containerId) {
        expirePendingInteractions();
        PendingInteraction interaction = pendingInteractions.pollFirst();
        if (interaction == null || !interaction.hudRequest() || isWindowOpen) {
            return false;
        }

        hudContainerId = containerId;
        return true;
    }

    /** Returns true if the offers belong to a screen suppressed by {@link #claimHudScreen(int)}. */
    public static boolean completeHudOffers(int containerId) {
        if (hudContainerId != containerId) {
            return false;
        }

        hudContainerId = Integer.MIN_VALUE;
        return true;
    }
    public static boolean isWindowOpen() {
        return isWindowOpen;
    }

    public static void setWindowOpen(boolean windowOpen) {
        isWindowOpen = windowOpen;
    }

    private record PendingInteraction(boolean hudRequest, long sentAtMs) {}
}
