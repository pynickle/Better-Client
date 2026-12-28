package com.euphony.better_client.service;

import com.euphony.better_client.service.TradingHudGuard.HeldItemState;
import com.euphony.better_client.service.TradingHudGuard.MerchantKind;
import com.euphony.better_client.service.TradingHudGuard.TargetState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TradingHudGuardTest {
    private static TargetState idleVillager() {
        return new TargetState(MerchantKind.VILLAGER, true, false, false, false, true, false, false, false);
    }

    private static TargetState idleWanderingTrader() {
        return new TargetState(MerchantKind.WANDERING_TRADER, true, false, false, false, false, false, false, false);
    }

    private static TargetState goblinTraderLikeMerchant() {
        return new TargetState(MerchantKind.OTHER_MERCHANT, true, false, false, false, false, true, false, false);
    }

    @Test
    void onlyVanillaVillagerAndWanderingTraderAreSupportedForHudProbing() {
        assertTrue(TradingHudGuard.isSupportedForHudProbe(MerchantKind.VILLAGER));
        assertTrue(TradingHudGuard.isSupportedForHudProbe(MerchantKind.WANDERING_TRADER));
        assertFalse(TradingHudGuard.isSupportedForHudProbe(MerchantKind.OTHER_MERCHANT));
        assertFalse(TradingHudGuard.isSupportedForHudProbe(MerchantKind.NONE));
    }

    @Test
    void nonVillagerMerchantsSuchAsGoblinTradersAreBlockedForHudAndPlayerQueue() {
        TargetState goblin = goblinTraderLikeMerchant();
        HeldItemState empty = HeldItemState.empty();

        assertFalse(TradingHudGuard.canAutoRequestHud(goblin, empty, false, false, true, false));
        assertFalse(TradingHudGuard.canAutoRequestHud(goblin, empty, false, false, true, true));
        assertFalse(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(goblin, empty, false, true, false));
        assertFalse(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(goblin, empty, false, false, true));

        TargetState nonMerchant = new TargetState(MerchantKind.NONE, true, false, false, false, true, false, false, false);
        assertFalse(TradingHudGuard.canAutoRequestHud(nonMerchant, empty, false, false, true, true));
        assertFalse(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(nonMerchant, empty, false, false, true));
    }

    @Test
    void idleVanillaVillagerAndWanderingTraderAllowHudRequestsWithNormalHeldItem() {
        HeldItemState empty = HeldItemState.empty();

        assertTrue(TradingHudGuard.canAutoRequestHud(idleVillager(), empty, false, false, true, false));
        assertTrue(TradingHudGuard.canAutoRequestHud(idleVillager(), empty, false, false, true, true));
        assertTrue(TradingHudGuard.canAutoRequestHud(idleWanderingTrader(), empty, false, false, true, false));
        assertTrue(TradingHudGuard.canAutoRequestHud(idleWanderingTrader(), empty, false, false, true, true));
    }

    @Test
    void deadBabyTradingSleepingOrUnemployedTargetsAreRejected() {
        HeldItemState empty = HeldItemState.empty();

        assertFalse(TradingHudGuard.canAutoRequestHud(
                new TargetState(MerchantKind.VILLAGER, false, false, false, false, true, false, false, false),
                empty, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(
                new TargetState(MerchantKind.VILLAGER, true, true, false, false, true, false, false, false),
                empty, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(
                new TargetState(MerchantKind.VILLAGER, true, false, true, false, true, false, false, false),
                empty, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(
                new TargetState(MerchantKind.VILLAGER, true, false, false, true, true, false, false, false),
                empty, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(
                new TargetState(MerchantKind.VILLAGER, true, false, false, false, false, false, false, false),
                empty, false, false, true, true));

        assertFalse(TradingHudGuard.canAutoRequestHud(
                new TargetState(MerchantKind.WANDERING_TRADER, false, false, false, false, false, false, false, false),
                empty, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(
                new TargetState(MerchantKind.WANDERING_TRADER, true, false, true, false, false, false, false, false),
                empty, false, false, true, true));
    }

    @Test
    void nameTagsAlwaysBlockHudProbingOnBothVillagerAndWanderingTrader() {
        HeldItemState namedTag = new HeldItemState(true, true, false, false, false, false, false, false, false, true);
        HeldItemState unnamedTag = new HeldItemState(true, false, false, false, false, false, false, false, false, true);

        assertFalse(TradingHudGuard.canAutoRequestHud(idleVillager(), namedTag, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleVillager(), unnamedTag, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleWanderingTrader(), namedTag, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleWanderingTrader(), unnamedTag, false, false, true, true));
    }

    @Test
    void spawnEggsAndEquippableOnInteractItemsBlockHudProbingOnBothVillagerAndWanderingTrader() {
        HeldItemState villagerEgg = new HeldItemState(false, false, true, true, true, false, false, false, false, true);
        HeldItemState wanderingEgg = new HeldItemState(false, false, true, true, false, false, false, false, false, true);
        HeldItemState unrelatedEgg = new HeldItemState(false, false, true, false, false, false, false, false, false, true);
        HeldItemState equippable = new HeldItemState(false, false, false, false, false, false, false, true, false, true);

        assertFalse(TradingHudGuard.canAutoRequestHud(idleVillager(), villagerEgg, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleVillager(), unrelatedEgg, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleWanderingTrader(), villagerEgg, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleWanderingTrader(), wanderingEgg, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleWanderingTrader(), unrelatedEgg, false, false, true, true));

        assertFalse(TradingHudGuard.canAutoRequestHud(idleVillager(), equippable, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleWanderingTrader(), equippable, false, false, true, true));
        assertTrue(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleVillager(), equippable, false, false, true));
    }

    @Test
    void leashLeadAndShearInteractionsBlockHudProbingWhenApplicable() {
        TargetState leashableVillager =
                new TargetState(MerchantKind.VILLAGER, true, false, false, false, true, true, false, false);
        TargetState leashedVillager =
                new TargetState(MerchantKind.VILLAGER, true, false, false, false, true, true, true, false);
        TargetState playerLeashedVillager =
                new TargetState(MerchantKind.VILLAGER, true, false, false, false, true, true, true, true);

        HeldItemState lead = new HeldItemState(false, false, false, false, false, true, false, false, false, true);
        HeldItemState shears = new HeldItemState(false, false, false, false, false, false, true, false, false, true);

        // Holding lead on a vanilla non-leashable villager is harmless, but blocked if leashable.
        assertTrue(TradingHudGuard.canAutoRequestHud(idleVillager(), lead, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(leashableVillager, lead, false, false, true, false));
        assertFalse(TradingHudGuard.canAutoRequestHud(leashableVillager, lead, false, false, true, true));

        // Interacting with an entity leashed to the player would untie it.
        assertFalse(TradingHudGuard.canAutoRequestHud(playerLeashedVillager, HeldItemState.empty(), false, false, true, false));
        assertFalse(TradingHudGuard.canAutoRequestHud(playerLeashedVillager, HeldItemState.empty(), false, false, true, true));

        // 26.x shears detach leash connections; 1.21.1 does not.
        assertTrue(TradingHudGuard.canAutoRequestHud(leashedVillager, shears, false, false, true, false));
        assertFalse(TradingHudGuard.canAutoRequestHud(leashedVillager, shears, false, false, true, true));
        assertTrue(TradingHudGuard.canAutoRequestHud(idleVillager(), shears, false, false, true, true));

        // 26.x sneak-interact can re-leash player-held mobs onto a leashable target.
        assertTrue(TradingHudGuard.canAutoRequestHud(leashableVillager, HeldItemState.empty(), false, true, true, false));
        assertFalse(TradingHudGuard.canAutoRequestHud(leashableVillager, HeldItemState.empty(), false, true, true, true));
    }

    @Test
    void spectatorSneakingDisabledItemAndCooldownGateHudProbing() {
        HeldItemState empty = HeldItemState.empty();
        HeldItemState disabled = new HeldItemState(false, false, false, false, false, false, false, false, false, false);
        HeldItemState coolingDown = new HeldItemState(false, false, false, false, false, false, false, false, true, true);

        assertFalse(TradingHudGuard.canAutoRequestHud(idleVillager(), empty, true, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleVillager(), empty, false, true, false, true));
        assertTrue(TradingHudGuard.canAutoRequestHud(idleVillager(), empty, false, true, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleVillager(), disabled, false, false, true, true));
        assertFalse(TradingHudGuard.canAutoRequestHud(idleVillager(), coolingDown, false, false, true, true));
    }

    @Test
    void playerInteractDistinguishesNamedVsUnnamedTagsAndLegacyVsModernSpawnEggs() {
        HeldItemState namedTag = new HeldItemState(true, true, false, false, false, false, false, false, false, true);
        HeldItemState unnamedTag = new HeldItemState(true, false, false, false, false, false, false, false, false, true);

        // Named Name Tag consumes interaction without opening a merchant screen; unnamed falls through to trading.
        assertFalse(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleVillager(), namedTag, false, true, false));
        assertFalse(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleWanderingTrader(), namedTag, false, false, true));
        assertTrue(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleVillager(), unnamedTag, false, true, false));
        assertTrue(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleWanderingTrader(), unnamedTag, false, false, true));

        // Villager spawn egg on Villager spawns a baby instead of opening a screen across all versions.
        HeldItemState matchingVillagerEgg = new HeldItemState(false, false, true, true, true, false, false, false, false, true);
        assertFalse(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleVillager(), matchingVillagerEgg, false, true, false));
        assertFalse(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleVillager(), matchingVillagerEgg, false, false, true));

        // Villager spawn egg on WanderingTrader is blocked in 1.21.1/26.1.2 (legacy guard), but opens trade in 26.4.
        HeldItemState villagerEggOnTrader = new HeldItemState(false, false, true, false, true, false, false, false, false, true);
        assertFalse(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleWanderingTrader(), villagerEggOnTrader, false, true, false));
        assertTrue(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleWanderingTrader(), villagerEggOnTrader, false, false, true));

        // Unrelated spawn egg does not spawn offspring and still opens the vanilla trading screen on manual click.
        HeldItemState unrelatedEgg = new HeldItemState(false, false, true, false, false, false, false, false, false, true);
        assertTrue(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleVillager(), unrelatedEgg, false, true, false));
        assertTrue(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleVillager(), unrelatedEgg, false, false, true));

        // Cooldown and spectator block player merchant screen expectations.
        HeldItemState coolingDown = new HeldItemState(false, false, false, false, false, false, false, false, true, true);
        assertFalse(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleVillager(), coolingDown, false, false, true));
        assertFalse(TradingHudGuard.expectsVanillaMerchantScreenOnPlayerInteract(idleVillager(), HeldItemState.empty(), true, false, true));
    }
}
