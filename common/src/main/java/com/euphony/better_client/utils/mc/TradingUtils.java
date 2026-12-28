package com.euphony.better_client.utils.mc;

import com.euphony.better_client.service.TradingHudGuard;
import com.euphony.better_client.service.TradingHudGuard.HeldItemState;
import com.euphony.better_client.service.TradingHudGuard.MerchantKind;
import com.euphony.better_client.service.TradingHudGuard.TargetState;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.NameTagItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.item.trading.Merchant;
import org.jetbrains.annotations.Nullable;

import static com.euphony.better_client.BetterClient.config;

public class TradingUtils {
    private static final boolean LEGACY_VILLAGER_SPAWN_EGG_GUARD = false;
    private static final boolean MODERN_LEASH_MECHANICS = true;

    public static MerchantKind classifyEntity(@Nullable Entity entity) {
        if (!(entity instanceof Merchant)) {
            return MerchantKind.NONE;
        }

        Class<?> entityClass = entity.getClass();
        if (entityClass == Villager.class && entity.getType() == EntityTypes.VILLAGER) {
            return MerchantKind.VILLAGER;
        }
        if (entityClass == WanderingTrader.class && entity.getType() == EntityTypes.WANDERING_TRADER) {
            return MerchantKind.WANDERING_TRADER;
        }
        return MerchantKind.OTHER_MERCHANT;
    }

    public static boolean isTradableMerchant(@Nullable Entity entity) {
        return canAutoRequestHud(entity, Minecraft.getInstance().player, config.enableTradingHudWhileSneaking);
    }

    public static boolean canAutoRequestHud(
            @Nullable Entity entity, @Nullable Player player, boolean allowWhileSneaking) {
        if (entity == null) {
            return false;
        }

        TargetState target = buildTargetState(entity, player);
        HeldItemState mainHand = player != null
                ? buildHeldItemState(player.getMainHandItem(), entity, player)
                : HeldItemState.empty();
        boolean spectator = player != null && player.isSpectator();
        boolean sneaking = player != null && player.isShiftKeyDown();

        return TradingHudGuard.canAutoRequestHud(
                target, mainHand, spectator, sneaking, allowWhileSneaking, MODERN_LEASH_MECHANICS);
    }

    @Nullable
    public static Entity getCrosshairTradableEntity(Minecraft minecraft, boolean isWindowOpen) {
        return getCrosshairTradableEntity(minecraft, isWindowOpen, config.enableTradingHudWhileSneaking);
    }

    @Nullable
    public static Entity getCrosshairTradableEntity(
            Minecraft minecraft, boolean isWindowOpen, boolean allowWhileSneaking) {
        if (isWindowOpen || minecraft.player == null) {
            return null;
        }

        Entity crosshairTarget = minecraft.crosshairPickEntity;
        return canAutoRequestHud(crosshairTarget, minecraft.player, allowWhileSneaking) ? crosshairTarget : null;
    }

    /**
     * The server opens a vanilla {@code MenuType.MERCHANT} screen for an automatic HUD probe only
     * for a living, idle vanilla villager or wandering trader with a safe held item.
     */
    public static boolean expectsMerchantScreen(@Nullable Entity entity) {
        return canAutoRequestHud(entity, Minecraft.getInstance().player, config.enableTradingHudWhileSneaking);
    }

    /**
     * True when a player-initiated right-click with {@code hand} is expected to open a vanilla
     * {@code MenuType.MERCHANT} screen on the server.
     */
    public static boolean expectsMerchantScreenOnPlayerInteract(
            @Nullable Entity entity, @Nullable Player player, InteractionHand hand) {
        if (entity == null || player == null) {
            return false;
        }

        TargetState target = buildTargetState(entity, player);
        HeldItemState handItem = buildHeldItemState(player.getItemInHand(hand), entity, player);

        return TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(
                target, handItem, player.isSpectator(), LEGACY_VILLAGER_SPAWN_EGG_GUARD, MODERN_LEASH_MECHANICS);
    }

    private static TargetState buildTargetState(Entity entity, @Nullable Player player) {
        MerchantKind kind = classifyEntity(entity);
        boolean alive = entity.isAlive();
        boolean baby;
        boolean trading;
        boolean sleeping;
        if (entity instanceof AbstractVillager villager) {
            baby = villager.isBaby();
            trading = villager.isTrading();
            sleeping = villager.isSleeping();
        } else {
            baby = entity instanceof LivingEntity living && living.isBaby();
            trading = entity instanceof Merchant merchant && merchant.getTradingPlayer() != null;
            sleeping = entity instanceof LivingEntity living && living.isSleeping();
        }

        boolean hasTradingProfession = false;
        if (entity instanceof Villager villager) {
            Holder<VillagerProfession> profession = villager.getVillagerData().profession();
            hasTradingProfession = !profession.is(VillagerProfession.NONE) && !profession.is(VillagerProfession.NITWIT);
        }

        boolean leashable = false;
        boolean leashed = false;
        boolean leashedByPlayer = false;
        if (entity instanceof Leashable leashableEntity) {
            leashable = leashableEntity.canBeLeashed();
            leashed = leashableEntity.isLeashed();
            leashedByPlayer = player != null && leashableEntity.getLeashHolder() == player;
        }

        return new TargetState(
                kind, alive, baby, trading, sleeping, hasTradingProfession, leashable, leashed, leashedByPlayer);
    }

    private static HeldItemState buildHeldItemState(ItemStack stack, Entity entity, Player player) {
        boolean nameTag = stack.is(Items.NAME_TAG) || stack.getItem() instanceof NameTagItem;
        boolean named = nameTag && stack.has(DataComponents.CUSTOM_NAME);
        boolean spawnEgg = stack.getItem() instanceof SpawnEggItem;
        boolean spawnsTargetEntity = spawnEgg && SpawnEggItem.spawnsEntity(stack, entity.getType());
        boolean villagerSpawnEgg = stack.is(Items.VILLAGER_SPAWN_EGG);
        boolean lead = stack.is(Items.LEAD);
        boolean shears = stack.is(Items.SHEARS);
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        boolean equippableOnInteract = equippable != null && equippable.equipOnInteract();
        boolean onCooldown = player.getCooldowns().isOnCooldown(stack);
        boolean itemEnabled = stack.isItemEnabled(player.level().enabledFeatures());

        return new HeldItemState(
                nameTag,
                named,
                spawnEgg,
                spawnsTargetEntity,
                villagerSpawnEgg,
                lead,
                shears,
                equippableOnInteract,
                onCooldown,
                itemEnabled);
    }
}
