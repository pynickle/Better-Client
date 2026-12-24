package com.euphony.better_client.service;

import com.euphony.better_client.service.PotionBarCache.EffectAdapter;
import com.euphony.better_client.service.PotionBarCache.VisibleEntry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PotionBarCacheTest {
    private static final Object LEVEL_A = new Object();
    private static final Object LEVEL_B = new Object();
    private static final Object PLAYER_A = new Object();
    private static final Object PLAYER_A_RESPAWNED = new Object();
    private static final Object PLAYER_B = new Object();
    private static final UUID PLAYER_ID_A = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID PLAYER_ID_B = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private record FakeId(String namespace, String path) {
        @Override
        public String toString() {
            throw new AssertionError("Effect ordering must not stringify identifiers");
        }
    }

    private static final class FakeEffect {
        int duration;
        int amplifier;
        boolean ambient;
        boolean showIcon;
        boolean infinite;

        FakeEffect(int duration, int amplifier, boolean ambient, boolean showIcon, boolean infinite) {
            this.duration = duration;
            this.amplifier = amplifier;
            this.ambient = ambient;
            this.showIcon = showIcon;
            this.infinite = infinite;
        }
    }

    private static final class FakeAdapter implements EffectAdapter<String, FakeEffect, FakeId, String> {
        private final Map<String, FakeId> ids;
        private final Map<String, Integer> colors;
        int idLookups;
        int spriteLookups;
        int colorLookups;

        FakeAdapter(Map<String, FakeId> ids, Map<String, Integer> colors) {
            this.ids = ids;
            this.colors = colors;
        }

        @Override
        public boolean showIcon(FakeEffect effect) {
            return effect.showIcon;
        }

        @Override
        public boolean isAmbient(FakeEffect effect) {
            return effect.ambient;
        }

        @Override
        public boolean isInfiniteDuration(FakeEffect effect) {
            return effect.infinite;
        }

        @Override
        public int duration(FakeEffect effect) {
            return effect.duration;
        }

        @Override
        public int amplifier(FakeEffect effect) {
            return effect.amplifier;
        }

        @Override
        public FakeId id(String key, FakeEffect effect) {
            idLookups++;
            return ids.get(key);
        }

        @Override
        public String namespace(FakeId id) {
            return id.namespace();
        }

        @Override
        public String path(FakeId id) {
            return id.path();
        }

        @Override
        public String sprite(String key, FakeEffect effect) {
            spriteLookups++;
            FakeId id = ids.get(key);
            return id.namespace() + ":mob_effect/" + id.path();
        }

        @Override
        public int barColor(String key, FakeEffect effect) {
            colorLookups++;
            if (effect.ambient || effect.infinite) {
                return 0xFF7DB9FF;
            }
            return colors.getOrDefault(key, 0xFF62D88B);
        }
    }

    @Test
    void filtersHiddenAndAmbientEffectsAndSortsByIdentifierAndAmplifierWithoutStringifying() {
        Map<String, FakeId> ids = Map.of(
                "speed", new FakeId("minecraft", "speed"),
                "haste", new FakeId("minecraft", "haste"),
                "mod_buff", new FakeId("alpha", "zeta"),
                "hidden_icon", new FakeId("minecraft", "absorption"),
                "beacon", new FakeId("minecraft", "regeneration"),
                "dup_a", new FakeId("minecraft", "unknown"),
                "dup_b", new FakeId("minecraft", "unknown"));
        Map<String, Integer> colors = Map.of(
                "speed", 0xFF62D8A6,
                "haste", 0xFFE4C957,
                "mod_buff", 0xFF123456);
        FakeAdapter adapter = new FakeAdapter(ids, colors);
        PotionBarCache<String, FakeEffect, FakeId, String> cache = new PotionBarCache<>(adapter);

        Map<String, FakeEffect> active = new LinkedHashMap<>();
        active.put("speed", new FakeEffect(600, 1, false, true, false));
        active.put("hidden_icon", new FakeEffect(400, 0, false, false, false));
        active.put("beacon", new FakeEffect(220, 0, true, true, false));
        active.put("haste", new FakeEffect(1200, 0, false, true, false));
        active.put("mod_buff", new FakeEffect(300, 2, false, true, false));
        active.put("dup_a", new FakeEffect(100, 2, false, true, false));
        active.put("dup_b", new FakeEffect(100, 0, false, true, false));

        List<VisibleEntry<String, FakeEffect, FakeId, String>> visible =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, true, 8);

        assertEquals(
                List.of("mod_buff", "haste", "speed", "dup_b", "dup_a"),
                visible.stream().map(VisibleEntry::key).toList());
        assertEquals("alpha:mob_effect/zeta", visible.get(0).sprite());
        assertEquals(0xFF123456, visible.get(0).barColor());
        assertEquals(0xFFE4C957, visible.get(1).barColor());
        assertEquals(0xFF62D8A6, visible.get(2).barColor());

        // Showing ambient effects immediately includes the ambient regeneration effect in sorted order.
        List<VisibleEntry<String, FakeEffect, FakeId, String>> withAmbient =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertEquals(
                List.of("mod_buff", "haste", "beacon", "speed", "dup_b", "dup_a"),
                withAmbient.stream().map(VisibleEntry::key).toList());
        assertEquals(0xFF7DB9FF, withAmbient.get(2).barColor());
    }

    @Test
    void reusesCachedEntriesAcrossFramesAndDurationCountdownsWithoutReResolvingMetadata() {
        Map<String, FakeId> ids = Map.of(
                "speed", new FakeId("minecraft", "speed"),
                "haste", new FakeId("minecraft", "haste"));
        FakeAdapter adapter = new FakeAdapter(ids, Map.of("speed", 0xFF62D8A6, "haste", 0xFFE4C957));
        PotionBarCache<String, FakeEffect, FakeId, String> cache = new PotionBarCache<>(adapter);

        FakeEffect speed = new FakeEffect(600, 0, false, true, false);
        FakeEffect haste = new FakeEffect(1200, 1, false, true, false);
        Map<String, FakeEffect> active = new LinkedHashMap<>();
        active.put("speed", speed);
        active.put("haste", haste);

        List<VisibleEntry<String, FakeEffect, FakeId, String>> first =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        int idsAfterFirst = adapter.idLookups;
        int spritesAfterFirst = adapter.spriteLookups;
        int colorsAfterFirst = adapter.colorLookups;

        // Same-tick frame hit
        List<VisibleEntry<String, FakeEffect, FakeId, String>> sameFrame =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertSame(first, sameFrame);

        // Subsequent ticks counting down duration are still cache hits with dynamic progress.
        speed.duration = 300;
        haste.duration = 900;
        List<VisibleEntry<String, FakeEffect, FakeId, String>> afterCountdown =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertSame(first, afterCountdown);
        assertEquals(idsAfterFirst, adapter.idLookups);
        assertEquals(spritesAfterFirst, adapter.spriteLookups);
        assertEquals(colorsAfterFirst, adapter.colorLookups);
        assertEquals(0.75F, afterCountdown.get(0).progress(haste.duration), 1e-5F);
        assertEquals(0.5F, afterCountdown.get(1).progress(speed.duration), 1e-5F);
    }

    @Test
    void tracksMaxDurationAcrossRefreshesExpirationsAmplifierChangesAndInfiniteTransitions() {
        Map<String, FakeId> ids = Map.of(
                "speed", new FakeId("minecraft", "speed"),
                "night_vision", new FakeId("minecraft", "night_vision"));
        FakeAdapter adapter = new FakeAdapter(ids, Map.of());
        PotionBarCache<String, FakeEffect, FakeId, String> cache = new PotionBarCache<>(adapter);

        FakeEffect speed = new FakeEffect(600, 0, false, true, false);
        Map<String, FakeEffect> active = new LinkedHashMap<>();
        active.put("speed", speed);

        List<VisibleEntry<String, FakeEffect, FakeId, String>> initial =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertEquals(600, initial.get(0).maxDuration());

        // In-place duration increase refreshes maxDuration immediately.
        speed.duration = 1200;
        List<VisibleEntry<String, FakeEffect, FakeId, String>> refreshed =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertNotSame(initial, refreshed);
        assertEquals(1200, refreshed.get(0).maxDuration());
        assertEquals(1.0F, refreshed.get(0).progress(speed.duration), 1e-5F);

        // Replacement packet with shorter duration for same amplifier keeps higher maxDuration.
        active.put("speed", new FakeEffect(300, 0, false, true, false));
        List<VisibleEntry<String, FakeEffect, FakeId, String>> replacedShorter =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertEquals(1200, replacedShorter.get(0).maxDuration());
        assertEquals(0.25F, replacedShorter.get(0).progress(300), 1e-5F);

        // Upgrading amplifier prunes old amplifier's maxDuration so downgrading later starts fresh.
        active.put("speed", new FakeEffect(1800, 1, false, true, false));
        List<VisibleEntry<String, FakeEffect, FakeId, String>> upgraded =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertEquals(1800, upgraded.get(0).maxDuration());

        active.put("speed", new FakeEffect(200, 0, false, true, false));
        List<VisibleEntry<String, FakeEffect, FakeId, String>> downgraded =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertEquals(200, downgraded.get(0).maxDuration());
        assertEquals(1.0F, downgraded.get(0).progress(200), 1e-5F);

        // Switching to infinite reports full progress and prunes finite maxDuration.
        active.put("speed", new FakeEffect(-1, 0, false, true, true));
        List<VisibleEntry<String, FakeEffect, FakeId, String>> infinite =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertTrue(infinite.get(0).infiniteDuration());
        assertEquals(1.0F, infinite.get(0).progress(-1), 1e-5F);

        active.put("speed", new FakeEffect(100, 0, false, true, false));
        List<VisibleEntry<String, FakeEffect, FakeId, String>> backToFinite =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertEquals(100, backToFinite.get(0).maxDuration());

        // Removing effect while another effect remains prunes expired entry so re-applying starts fresh.
        active.put("night_vision", new FakeEffect(500, 0, false, true, false));
        cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        active.remove("speed");
        cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);

        active.put("speed", new FakeEffect(40, 0, false, true, false));
        List<VisibleEntry<String, FakeEffect, FakeId, String>> reapplied =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
        assertEquals(40, reapplied.get(1).maxDuration());
        assertEquals(1.0F, reapplied.get(1).progress(40), 1e-5F);
    }

    @Test
    void invalidatesOnInPlaceMutationsSwapsMaxEffectsAndContextChanges() {
        Map<String, FakeId> ids = Map.of(
                "speed", new FakeId("minecraft", "speed"),
                "haste", new FakeId("minecraft", "haste"),
                "strength", new FakeId("minecraft", "strength"));
        FakeAdapter adapter = new FakeAdapter(ids, Map.of());
        PotionBarCache<String, FakeEffect, FakeId, String> cache = new PotionBarCache<>(adapter);

        FakeEffect speed = new FakeEffect(600, 0, false, true, false);
        FakeEffect haste = new FakeEffect(400, 0, false, true, false);
        Map<String, FakeEffect> active = new LinkedHashMap<>();
        active.put("speed", speed);
        active.put("haste", haste);

        // Exceeding maxEffects hides the bar while still tracking maxDurations.
        List<VisibleEntry<String, FakeEffect, FakeId, String>> capped =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 1);
        assertTrue(capped.isEmpty());
        speed.duration = 900;
        assertTrue(cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 1).isEmpty());

        // Raising maxEffects immediately invalidates and exposes the tracked maxDuration.
        List<VisibleEntry<String, FakeEffect, FakeId, String>> uncapped =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 2);
        assertEquals(2, uncapped.size());
        assertEquals(900, uncapped.get(1).maxDuration());

        // Negative maxEffects behaves like 0.
        assertTrue(cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, -3).isEmpty());
        uncapped = cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 4);
        assertEquals(2, uncapped.size());

        // In-place mutation (e.g., hiddenEffect downgrade changing amplifier/showIcon/ambient) invalidates immediately.
        haste.showIcon = false;
        List<VisibleEntry<String, FakeEffect, FakeId, String>> afterHideIcon =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 4);
        assertEquals(List.of("speed"), afterHideIcon.stream().map(VisibleEntry::key).toList());

        haste.showIcon = true;
        haste.ambient = true;
        List<VisibleEntry<String, FakeEffect, FakeId, String>> afterAmbientFlip =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 4);
        assertEquals(0xFF7DB9FF, afterAmbientFlip.get(0).barColor());

        // Same-size map swap (remove haste, add strength) invalidates immediately.
        active.remove("haste");
        active.put("strength", new FakeEffect(500, 0, false, true, false));
        List<VisibleEntry<String, FakeEffect, FakeId, String>> afterSwap =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 4);
        assertEquals(List.of("speed", "strength"), afterSwap.stream().map(VisibleEntry::key).toList());

        // Respawning same player UUID in same level invalidates snapshot without clearing maxDuration.
        speed.duration = 450;
        List<VisibleEntry<String, FakeEffect, FakeId, String>> sameUuidRespawn =
                cache.getVisibleEntries(LEVEL_A, PLAYER_A_RESPAWNED, PLAYER_ID_A, active, false, 4);
        assertNotSame(afterSwap, sameUuidRespawn);
        assertEquals(900, sameUuidRespawn.get(0).maxDuration());

        // Changing level resets maxDurations immediately.
        List<VisibleEntry<String, FakeEffect, FakeId, String>> newLevel =
                cache.getVisibleEntries(LEVEL_B, PLAYER_A_RESPAWNED, PLAYER_ID_A, active, false, 4);
        assertEquals(450, newLevel.get(0).maxDuration());

        // Changing player UUID (even on the same player reference) resets maxDurations immediately.
        speed.duration = 250;
        List<VisibleEntry<String, FakeEffect, FakeId, String>> samePlayerNewUuid =
                cache.getVisibleEntries(LEVEL_B, PLAYER_A_RESPAWNED, PLAYER_ID_B, active, false, 4);
        assertEquals(250, samePlayerNewUuid.get(0).maxDuration());

        // Changing player instance and UUID resets maxDurations immediately.
        speed.duration = 200;
        List<VisibleEntry<String, FakeEffect, FakeId, String>> newPlayer =
                cache.getVisibleEntries(LEVEL_B, PLAYER_B, PLAYER_ID_A, active, false, 4);
        assertEquals(200, newPlayer.get(0).maxDuration());

        // Explicit reset clears maxDurations and snapshot.
        speed.duration = 100;
        cache.reset();
        List<VisibleEntry<String, FakeEffect, FakeId, String>> afterReset =
                cache.getVisibleEntries(LEVEL_B, PLAYER_B, PLAYER_ID_B, active, false, 4);
        assertEquals(100, afterReset.get(0).maxDuration());

        // Emptying activeEffects clears maxDurations so future effects start fresh.
        active.clear();
        assertTrue(cache.getVisibleEntries(LEVEL_B, PLAYER_B, PLAYER_ID_B, active, false, 4).isEmpty());
        active.put("speed", new FakeEffect(50, 0, false, true, false));
        List<VisibleEntry<String, FakeEffect, FakeId, String>> freshAfterEmpty =
                cache.getVisibleEntries(LEVEL_B, PLAYER_B, PLAYER_ID_B, active, false, 4);
        assertEquals(50, freshAfterEmpty.get(0).maxDuration());
    }

    @Test
    void cachedPreparationIsSignificantlyFasterThanLegacyPerFrameWork() {
        record BenchmarkId(String namespace, String path) {
            String prefixedSpritePath() {
                String combined = "mob_effect/" + path;
                for (int i = 0; i < combined.length(); i++) {
                    char c = combined.charAt(i);
                    if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '/' || c == '.')) {
                        throw new IllegalArgumentException(combined);
                    }
                }
                return combined;
            }

            @Override
            public String toString() {
                return namespace + ":" + path;
            }
        }

        record BenchmarkKey(BenchmarkId id, int amplifier) {
        }

        record LegacyEntry(String key, FakeEffect effect, BenchmarkKey durationKey, String sortId) {
        }

        Map<String, BenchmarkId> ids = Map.of(
                "speed", new BenchmarkId("minecraft", "speed"),
                "haste", new BenchmarkId("minecraft", "haste"),
                "strength", new BenchmarkId("minecraft", "strength"),
                "regeneration", new BenchmarkId("minecraft", "regeneration"),
                "resistance", new BenchmarkId("minecraft", "resistance"),
                "night_vision", new BenchmarkId("minecraft", "night_vision"));
        Map<String, Integer> colors = Map.of(
                "speed", 0xFF62D8A6,
                "haste", 0xFFE4C957,
                "strength", 0xFFD7594D,
                "regeneration", 0xFFEF7BC6,
                "resistance", 0xFFB88962,
                "night_vision", 0xFF5EA8E8);

        EffectAdapter<String, FakeEffect, BenchmarkId, BenchmarkId> adapter = new EffectAdapter<>() {
            @Override
            public boolean showIcon(FakeEffect effect) {
                return effect.showIcon;
            }

            @Override
            public boolean isAmbient(FakeEffect effect) {
                return effect.ambient;
            }

            @Override
            public boolean isInfiniteDuration(FakeEffect effect) {
                return effect.infinite;
            }

            @Override
            public int duration(FakeEffect effect) {
                return effect.duration;
            }

            @Override
            public int amplifier(FakeEffect effect) {
                return effect.amplifier;
            }

            @Override
            public BenchmarkId id(String key, FakeEffect effect) {
                return ids.get(key);
            }

            @Override
            public String namespace(BenchmarkId id) {
                return id.namespace();
            }

            @Override
            public String path(BenchmarkId id) {
                return id.path();
            }

            @Override
            public BenchmarkId sprite(String key, FakeEffect effect) {
                BenchmarkId id = ids.get(key);
                return new BenchmarkId(id.namespace(), id.prefixedSpritePath());
            }

            @Override
            public int barColor(String key, FakeEffect effect) {
                if (effect.ambient || effect.infinite) {
                    return 0xFF7DB9FF;
                }
                return colors.getOrDefault(key, 0xFF62D88B);
            }
        };

        int framesPerSample = 2000;
        int warmupRounds = 4;
        int measuredSamples = 7;

        LongSupplier runLegacy = () -> {
            Map<String, FakeEffect> active = createBenchmarkEffects();
            Map<BenchmarkKey, Integer> maxDurations = new HashMap<>();
            long checksum = 0L;
            for (int frame = 0; frame < framesPerSample; frame++) {
                advanceBenchmarkFrame(active, frame);

                List<LegacyEntry> visible = new ArrayList<>(active.size());
                Set<BenchmarkKey> currentKeys = HashSet.newHashSet(active.size());
                for (Map.Entry<String, FakeEffect> entry : active.entrySet()) {
                    FakeEffect effect = entry.getValue();
                    if (!effect.showIcon) {
                        continue;
                    }
                    BenchmarkId id = ids.get(entry.getKey());
                    BenchmarkKey key = new BenchmarkKey(id, effect.amplifier);
                    currentKeys.add(key);
                    if (!effect.infinite) {
                        maxDurations.merge(key, effect.duration, Math::max);
                    }
                    visible.add(new LegacyEntry(entry.getKey(), effect, key, id.toString()));
                }
                maxDurations.keySet().retainAll(currentKeys);
                if (visible.size() > 1) {
                    visible.sort(Comparator.comparing(LegacyEntry::sortId)
                            .thenComparingInt(e -> e.effect().amplifier));
                }
                for (LegacyEntry entry : visible) {
                    BenchmarkId id = entry.durationKey().id();
                    BenchmarkId sprite = new BenchmarkId(id.namespace(), id.prefixedSpritePath());
                    int maxDur = maxDurations.getOrDefault(entry.durationKey(), entry.effect().duration);
                    int fillWidth = Math.round(45.0F * Math.clamp((float) entry.effect().duration / maxDur, 0.0F, 1.0F));
                    int color = entry.effect().ambient || entry.effect().infinite
                            ? 0xFF7DB9FF
                            : colors.getOrDefault(entry.key(), 0xFF62D88B);
                    checksum = checksum * 31L + sprite.path().length() + fillWidth + color;
                }
            }
            return checksum;
        };

        LongSupplier runCached = () -> {
            Map<String, FakeEffect> active = createBenchmarkEffects();
            PotionBarCache<String, FakeEffect, BenchmarkId, BenchmarkId> cache = new PotionBarCache<>(adapter);
            long checksum = 0L;
            for (int frame = 0; frame < framesPerSample; frame++) {
                advanceBenchmarkFrame(active, frame);

                List<VisibleEntry<String, FakeEffect, BenchmarkId, BenchmarkId>> visible =
                        cache.getVisibleEntries(LEVEL_A, PLAYER_A, PLAYER_ID_A, active, false, 8);
                for (int i = 0; i < visible.size(); i++) {
                    VisibleEntry<String, FakeEffect, BenchmarkId, BenchmarkId> entry = visible.get(i);
                    int fillWidth = Math.round(45.0F * entry.progress(entry.effect().duration));
                    checksum = checksum * 31L + entry.sprite().path().length() + fillWidth + entry.barColor();
                }
            }
            return checksum;
        };

        for (int i = 0; i < warmupRounds; i++) {
            assertEquals(runLegacy.getAsLong(), runCached.getAsLong());
        }

        long[] legacyNanos = new long[measuredSamples];
        long[] cachedNanos = new long[measuredSamples];
        long legacyChecksum = 0L;
        long cachedChecksum = 0L;

        for (int i = 0; i < measuredSamples; i++) {
            if ((i & 1) == 0) {
                long start = System.nanoTime();
                legacyChecksum ^= runLegacy.getAsLong();
                legacyNanos[i] = System.nanoTime() - start;

                start = System.nanoTime();
                cachedChecksum ^= runCached.getAsLong();
                cachedNanos[i] = System.nanoTime() - start;
            } else {
                long start = System.nanoTime();
                cachedChecksum ^= runCached.getAsLong();
                cachedNanos[i] = System.nanoTime() - start;

                start = System.nanoTime();
                legacyChecksum ^= runLegacy.getAsLong();
                legacyNanos[i] = System.nanoTime() - start;
            }
        }

        assertEquals(legacyChecksum, cachedChecksum);

        Arrays.sort(legacyNanos);
        Arrays.sort(cachedNanos);
        long legacyMedian = legacyNanos[measuredSamples / 2];
        long cachedMedian = cachedNanos[measuredSamples / 2];
        assertTrue(
                cachedMedian * 10L <= legacyMedian * 9L,
                () -> "Expected >= 10% speedup on repeated frames, got legacyMedian="
                        + legacyMedian + "ns vs cachedMedian=" + cachedMedian + "ns");
    }

    private static void advanceBenchmarkFrame(Map<String, FakeEffect> active, int frame) {
        if (frame > 0 && (frame & 3) == 0) {
            for (FakeEffect effect : active.values()) {
                if (effect.duration > 1) {
                    effect.duration--;
                }
            }
        }
        // Simulate beacon refreshing an ambient effect every 320 frames (~4s at 80 FPS).
        if (frame > 0 && frame % 320 == 0) {
            active.put("haste", new FakeEffect(340, 1, true, true, false));
        }
    }

    private static Map<String, FakeEffect> createBenchmarkEffects() {
        Map<String, FakeEffect> active = new HashMap<>();
        active.put("speed", new FakeEffect(3600, 1, false, true, false));
        active.put("haste", new FakeEffect(340, 1, true, true, false));
        active.put("strength", new FakeEffect(3600, 1, false, true, false));
        active.put("regeneration", new FakeEffect(900, 0, false, true, false));
        active.put("resistance", new FakeEffect(3600, 0, false, true, false));
        active.put("night_vision", new FakeEffect(9600, 0, false, true, false));
        return active;
    }
}
