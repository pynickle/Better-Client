package com.euphony.better_client.service;

import java.util.Objects;

/**
 * Pure gating rules deciding whether an entity interaction is safe for automatic Trading HUD
 * probing or expected to open a vanilla {@code MenuType.MERCHANT} screen on player interaction.
 *
 * <p>Automatic probing sends a real entity-interaction packet, so it must stay restricted to
 * vanilla {@code Villager} and {@code WanderingTrader} entities with vanilla interaction semantics
 * and block any held item or leash state that could be consumed or alter world state instead of
 * opening the trading menu.
 */
public final class TradingHudGuard {
    private TradingHudGuard() {
    }

    public enum MerchantKind {
        VILLAGER,
        WANDERING_TRADER,
        OTHER_MERCHANT,
        NONE
    }

    public record TargetState(
            MerchantKind kind,
            boolean alive,
            boolean baby,
            boolean trading,
            boolean sleeping,
            boolean hasTradingProfession,
            boolean leashable,
            boolean leashed,
            boolean leashedByPlayer) {
        public TargetState {
            Objects.requireNonNull(kind, "kind");
        }
    }

    public record HeldItemState(
            boolean nameTag,
            boolean named,
            boolean spawnEgg,
            boolean spawnsTargetEntity,
            boolean villagerSpawnEgg,
            boolean lead,
            boolean shears,
            boolean equippableOnInteract,
            boolean onCooldown,
            boolean itemEnabled) {
        public static HeldItemState empty() {
            return new HeldItemState(false, false, false, false, false, false, false, false, false, true);
        }
    }

    /**
     * Only exact vanilla {@code Villager} and {@code WanderingTrader} classes have verified
     * vanilla interaction semantics and open {@code MenuType.MERCHANT}. Other {@code Merchant}
     * implementations or custom subclasses (such as Goblin Traders) may open custom menu types or
     * consume held items (favourite foods, leads, etc.) on right-click.
     */
    public static boolean isSupportedForHudProbe(MerchantKind kind) {
        return kind == MerchantKind.VILLAGER || kind == MerchantKind.WANDERING_TRADER;
    }

    public static boolean isIdleTradableTarget(TargetState target) {
        Objects.requireNonNull(target, "target");
        if (!isSupportedForHudProbe(target.kind())) {
            return false;
        }
        if (!target.alive() || target.baby() || target.trading() || target.sleeping()) {
            return false;
        }
        return target.kind() != MerchantKind.VILLAGER || target.hasTradingProfession();
    }

    /**
     * Returns true only when sending a synthetic main-hand entity-interaction packet to fetch
     * offers for the Trading HUD is safe and expected to reply with {@code MenuType.MERCHANT}.
     */
    public static boolean canAutoRequestHud(
            TargetState target,
            HeldItemState mainHand,
            boolean spectator,
            boolean sneaking,
            boolean allowWhileSneaking,
            boolean modernLeashMechanics) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(mainHand, "mainHand");

        if (spectator || (sneaking && !allowWhileSneaking)) {
            return false;
        }
        if (!isIdleTradableTarget(target)) {
            return false;
        }
        if (!mainHand.itemEnabled() || mainHand.onCooldown()) {
            return false;
        }
        if (mainHand.nameTag() || mainHand.spawnEgg() || mainHand.equippableOnInteract()) {
            return false;
        }
        if (hasLeashInteractionConflict(target, mainHand, sneaking, modernLeashMechanics)) {
            return false;
        }
        return true;
    }

    /**
     * Returns true when a player-initiated right-click with {@code handItem} is expected to open a
     * vanilla {@code MenuType.MERCHANT} screen on the server, so the pending-interaction queue must
     * reserve a player marker ahead of the packet.
     */
    public static boolean expectsVanillaMerchantScreenOnPlayerInteract(
            TargetState target,
            HeldItemState handItem,
            boolean spectator,
            boolean legacyVillagerSpawnEggGuard,
            boolean modernLeashMechanics) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(handItem, "handItem");

        if (spectator || !isIdleTradableTarget(target)) {
            return false;
        }
        if (!handItem.itemEnabled() || handItem.onCooldown()) {
            return false;
        }
        if (handItem.nameTag() && handItem.named()) {
            return false;
        }
        if (handItem.spawnEgg()
                && target.kind() == MerchantKind.VILLAGER
                && handItem.spawnsTargetEntity()) {
            return false;
        }
        if (legacyVillagerSpawnEggGuard && handItem.villagerSpawnEgg()) {
            return false;
        }
        if (target.leashedByPlayer()) {
            return false;
        }
        if (handItem.lead() && target.leashable()) {
            return false;
        }
        if (modernLeashMechanics && handItem.shears() && target.leashed()) {
            return false;
        }
        return true;
    }

    private static boolean hasLeashInteractionConflict(
            TargetState target, HeldItemState heldItem, boolean sneaking, boolean modernLeashMechanics) {
        if (target.leashedByPlayer()) {
            return true;
        }
        if (heldItem.lead() && target.leashable()) {
            return true;
        }
        if (modernLeashMechanics && heldItem.shears() && target.leashed()) {
            return true;
        }
        return modernLeashMechanics && sneaking && target.leashable();
    }
}
