package com.euphony.better_client.client.events;

import com.euphony.better_client.client.renderer.TradingHudRenderer;
import com.euphony.better_client.platform.Platform;
import com.euphony.better_client.utils.data.MerchantInfo;
import com.euphony.better_client.utils.mc.TradingUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.OptionalInt;

import static com.euphony.better_client.BetterClient.config;

public class TradingHudEvent {
    private static final int REQUEST_COOLDOWN_TICKS = 5;
    private static final long REQUEST_TIMEOUT_MS = 3000;
    private static final boolean EASY_VILLAGERS_LOADED = Platform.isModLoaded("easy_villagers");
    private static final ClassValue<EasyVillagersReflect> EASY_VILLAGERS_METHODS = new ClassValue<>() {
        @Override
        protected EasyVillagersReflect computeValue(Class<?> type) {
            return EasyVillagersReflect.resolve(type);
        }
    };
    private static boolean isWindowOpen = false;
    private static final Deque<PendingInteraction> pendingInteractions = new ArrayDeque<>();
    private static OptionalInt hudContainerId = OptionalInt.empty();
    private static int lastRequestedEntityId = Integer.MIN_VALUE;
    private static int lastRequestTick = Integer.MIN_VALUE;

    public static void clientLevelPost(ClientLevel clientLevel) {
        if (!config.enableTradingHud) {
            resetPendingInteractions();
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            resetPendingInteractions();
            return;
        }

        if (minecraft.gui.screen() != null) {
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

            // A busy or sleeping villager never replies with a screen. Leave it untracked so the
            // next real trader is not paired with a request that cannot complete.
            if (!TradingUtils.expectsMerchantScreen(entity)) {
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
        TradingHudRenderer.invalidateLayoutCache();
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
        trackPendingInteraction(true);
        player.connection.send(packet);
    }

    /** Records a player click whose packet can open a merchant screen, in send order. */
    public static void markPlayerMerchantInteraction() {
        trackPendingInteraction(false);
    }

    /**
     * True when this block use itself opens a vanilla merchant menu. Item use and placement do not:
     * those successes still send a use-item-on packet, but no merchant screen follows.
     * Easy Villagers traders are included even though their block entity does not implement {@link Merchant}.
     */
    public static boolean blockUseOpensMerchant(LocalPlayer player, InteractionHand hand, BlockPos pos) {
        if (!config.enableTradingHud) {
            return false;
        }

        BlockEntity blockEntity = player.level().getBlockEntity(pos);
        if (blockEntity instanceof Merchant) {
            return true;
        }

        return easyVillagersTraderOpens(blockEntity, player, hand);
    }

    private static void trackPendingInteraction(boolean hudRequest) {
        pendingInteractions.addLast(new PendingInteraction(hudRequest, System.currentTimeMillis()));
        retireStaleInteractions();
    }

    /**
     * Drops a lost reply only when a newer interaction is waiting, and drops player markers that never
     * produced a merchant screen. A lone HUD request stays queued so a late reply is still suppressed
     * after the player looks away.
     */
    private static void retireStaleInteractions() {
        long now = System.currentTimeMillis();
        while (pendingInteractions.size() > 1 && isExpired(pendingInteractions.peekFirst(), now)) {
            pendingInteractions.pollFirst();
        }

        while (!pendingInteractions.isEmpty()
                && !pendingInteractions.peekFirst().hudRequest()
                && isExpired(pendingInteractions.peekFirst(), now)) {
            pendingInteractions.pollFirst();
        }
    }

    private static boolean isExpired(PendingInteraction interaction, long now) {
        return now - interaction.sentAtMs() > REQUEST_TIMEOUT_MS;
    }

    /**
     * Matches an incoming merchant screen with the oldest pending interaction, since the server answers
     * them in the order they were sent. Returns true when the screen answers a HUD request and must be suppressed.
     */
    public static boolean claimHudScreen(int containerId) {
        retireStaleInteractions();
        PendingInteraction interaction = pendingInteractions.pollFirst();
        if (interaction == null || !interaction.hudRequest()) {
            return false;
        }

        hudContainerId = OptionalInt.of(containerId);
        return true;
    }

    /** Drops a player marker whose click opened some other menu, such as the auto trader. */
    public static void discardPlayerInteractionForOtherScreen() {
        retireStaleInteractions();
        PendingInteraction interaction = pendingInteractions.peekFirst();
        if (interaction != null && !interaction.hudRequest()) {
            pendingInteractions.pollFirst();
        }
    }

    /** Returns true if the offers belong to a screen suppressed by {@link #claimHudScreen(int)}. */
    public static boolean completeHudOffers(int containerId) {
        if (hudContainerId.isEmpty() || hudContainerId.getAsInt() != containerId) {
            return false;
        }

        hudContainerId = OptionalInt.empty();
        return true;
    }

    public static boolean isWindowOpen() {
        return isWindowOpen;
    }

    public static void setWindowOpen(boolean windowOpen) {
        isWindowOpen = windowOpen;
    }

    public static void reset() {
        resetPendingInteractions();
        clearMerchantInfo();
    }

    private static void resetPendingInteractions() {
        pendingInteractions.clear();
        hudContainerId = OptionalInt.empty();
        isWindowOpen = false;
    }

    /**
     * Easy Villagers opens {@code MenuType.MERCHANT} from a villager stored on the block entity.
     * The auto trader exposes the same method but opens its own menu, so it is not a merchant screen.
     */
    private static boolean easyVillagersTraderOpens(BlockEntity blockEntity, LocalPlayer player, InteractionHand hand) {
        if (!EASY_VILLAGERS_LOADED || blockEntity == null) {
            return false;
        }
        EasyVillagersReflect reflect = EASY_VILLAGERS_METHODS.get(blockEntity.getClass());
        if (reflect == null) {
            return false;
        }

        try {
            boolean hasVillager = Boolean.TRUE.equals(reflect.hasVillager.invoke(blockEntity));
            boolean hasWorkstation = Boolean.TRUE.equals(reflect.hasWorkstation.invoke(blockEntity));
            if (player.isShiftKeyDown() && (hasVillager || hasWorkstation)) {
                return false;
            }

            ItemStack held = player.getItemInHand(hand);
            if (!hasVillager && isEasyVillagersVillagerItem(held)) {
                return false;
            }
            if (!hasWorkstation
                    && held.getItem() instanceof BlockItem blockItem
                    && reflect.isValidBlock != null
                    && Boolean.TRUE.equals(reflect.isValidBlock.invoke(blockEntity, blockItem.getBlock()))) {
                return false;
            }

            Object villager = reflect.getVillagerEntity.invoke(blockEntity);
            if (!(villager instanceof Villager trader) || trader.isBaby() || trader.isTrading() || trader.isSleeping()) {
                return false;
            }

            Holder<VillagerProfession> profession = trader.getVillagerData().profession();
            return !profession.is(VillagerProfession.NONE) && !profession.is(VillagerProfession.NITWIT);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }

    private static boolean isEasyVillagersVillagerItem(ItemStack held) {
        Identifier itemId = BuiltInRegistries.ITEM.getKey(held.getItem());
        return itemId != null
                && "easy_villagers".equals(itemId.getNamespace())
                && itemId.getPath().contains("villager");
    }

    private record EasyVillagersReflect(
            Method hasVillager, Method hasWorkstation, Method getVillagerEntity, Method isValidBlock) {
        private static EasyVillagersReflect resolve(Class<?> type) {
            if (type.getName().contains("AutoTrader")) {
                return null;
            }
            try {
                type.getMethod("openTradingGUI", Player.class);
                Method hasVillager = type.getMethod("hasVillager");
                Method hasWorkstation = type.getMethod("hasWorkstation");
                Method getVillagerEntity = type.getMethod("getVillagerEntity");
                Method isValidBlock = null;
                try {
                    isValidBlock = type.getMethod("isValidBlock", Block.class);
                } catch (NoSuchMethodException ignored) {
                }
                return new EasyVillagersReflect(hasVillager, hasWorkstation, getVillagerEntity, isValidBlock);
            } catch (NoSuchMethodException exception) {
                return null;
            }
        }
    }

    private record PendingInteraction(boolean hudRequest, long sentAtMs) {}
}
