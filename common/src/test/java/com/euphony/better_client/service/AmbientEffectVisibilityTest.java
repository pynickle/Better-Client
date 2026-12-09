package com.euphony.better_client.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AmbientEffectVisibilityTest {
    private record StubEffect(boolean visible, boolean ambient, String particle) {
    }

    private static List<String> filter(List<String> synced, boolean allSyncedAmbient, List<StubEffect> active) {
        return AmbientEffectVisibility.filterParticles(
                synced, allSyncedAmbient, active, StubEffect::visible, StubEffect::ambient, StubEffect::particle);
    }

    @Test
    void hudIconsAreHiddenOnlyForAmbientEffectsWhenFeatureAndHudToggleAreEnabled() {
        assertTrue(AmbientEffectVisibility.shouldHideHudIcon(true, true, true));
        assertFalse(AmbientEffectVisibility.shouldHideHudIcon(true, true, false));
        assertFalse(AmbientEffectVisibility.shouldHideHudIcon(true, false, true));
        assertFalse(AmbientEffectVisibility.shouldHideHudIcon(false, true, true));
    }

    @Test
    void particlesAreHiddenOnlyWhenFeatureAndParticleToggleAreEnabled() {
        assertTrue(AmbientEffectVisibility.shouldHideParticles(true, true));
        assertFalse(AmbientEffectVisibility.shouldHideParticles(true, false));
        assertFalse(AmbientEffectVisibility.shouldHideParticles(false, true));
    }

    @Test
    void allAmbientEffectsProduceNoParticles() {
        List<String> synced = List.of("beacon_haste", "conduit_power");
        List<StubEffect> active = List.of(
                new StubEffect(true, true, "beacon_haste"),
                new StubEffect(true, true, "conduit_power"));

        assertEquals(List.of(), filter(synced, true, active));
    }

    @Test
    void mixedAmbientAndPotionEffectsKeepOnlyVisibleNonAmbientParticles() {
        List<String> synced = List.of("beacon_haste", "night_vision");
        List<StubEffect> active = List.of(
                new StubEffect(true, true, "beacon_haste"),
                new StubEffect(true, false, "night_vision"),
                new StubEffect(false, false, "hidden_speed"));

        assertEquals(List.of("night_vision"), filter(synced, false, active));
    }

    @Test
    void nonAmbientEffectsReturnSyncedListUnchanged() {
        List<String> synced = List.of("night_vision", "fire_resistance");
        List<StubEffect> active = List.of(
                new StubEffect(true, false, "night_vision"),
                new StubEffect(true, false, "fire_resistance"),
                new StubEffect(false, true, "hidden_beacon"));

        assertSame(synced, filter(synced, false, active));
    }

    @Test
    void syncedAmbientFallbackHandlesMissingClientActiveEffects() {
        List<String> synced = List.of("server_particle");

        assertEquals(List.of(), filter(synced, true, List.of()));
        assertSame(synced, filter(synced, false, List.of()));
    }
}
