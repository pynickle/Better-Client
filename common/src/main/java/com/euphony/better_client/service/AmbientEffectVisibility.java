package com.euphony.better_client.service;

import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import static com.euphony.better_client.BetterClient.config;

/**
 * Pure visibility rules for hiding ambient status effect HUD icons and particles.
 */
public final class AmbientEffectVisibility {
    private AmbientEffectVisibility() {
    }

    public static boolean shouldHideHudIcon(MobEffectInstance effect) {
        return effect != null && shouldHideHudIcon(
                config.isHideAmbientEffectsEnabled(),
                config.hideAmbientEffectHud,
                effect.isAmbient());
    }

    public static boolean shouldHideHudIcon(boolean featureEnabled, boolean hideHudIcons, boolean ambient) {
        return featureEnabled && hideHudIcons && ambient;
    }

    public static boolean shouldHideParticles() {
        return shouldHideParticles(config.isHideAmbientEffectsEnabled(), config.hideAmbientEffectParticles);
    }

    public static boolean shouldHideParticles(boolean featureEnabled, boolean hideParticles) {
        return featureEnabled && hideParticles;
    }

    /**
     * Filters ambient status-effect particles out of a synced particle list for the local player.
     * When mixed ambient and non-ambient effects are active, only visible non-ambient effects remain.
     */
    public static <E, P> List<P> filterParticles(
            List<P> syncedParticles,
            boolean allSyncedAmbient,
            Collection<E> activeEffects,
            Predicate<E> isVisible,
            Predicate<E> isAmbient,
            Function<E, P> toParticle) {
        if (syncedParticles.isEmpty()) {
            return syncedParticles;
        }

        boolean hasVisibleAmbient = false;
        for (E effect : activeEffects) {
            if (isVisible.test(effect) && isAmbient.test(effect)) {
                hasVisibleAmbient = true;
                break;
            }
        }

        if (!hasVisibleAmbient) {
            return allSyncedAmbient ? List.of() : syncedParticles;
        }

        List<P> remaining = null;
        for (E effect : activeEffects) {
            if (isVisible.test(effect) && !isAmbient.test(effect)) {
                if (remaining == null) {
                    remaining = new ArrayList<>();
                }
                remaining.add(toParticle.apply(effect));
            }
        }
        return remaining == null ? List.of() : remaining;
    }
}
