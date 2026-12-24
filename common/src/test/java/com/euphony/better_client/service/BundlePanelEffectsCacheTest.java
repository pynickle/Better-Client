package com.euphony.better_client.service;

import com.euphony.better_client.service.BundlePanelEffectsCache.EffectAdapter;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static com.euphony.better_client.service.BundlePanelSession.Layout;
import static com.euphony.better_client.service.BundlePanelSession.LayoutInput;
import static com.euphony.better_client.service.BundlePanelSession.View;
import static org.junit.jupiter.api.Assertions.*;

class BundlePanelEffectsCacheTest {
    private static final Object LEVEL_A = new Object();
    private static final Object LEVEL_B = new Object();
    private static final Object PLAYER_A = new Object();
    private static final Object PLAYER_B = new Object();
    private static final Object FONT_A = new Object();
    private static final Object FONT_B = new Object();
    private static final Object LANG_A = new Object();
    private static final Object LANG_B = new Object();

    private static final class FakeEffect {
        String name;
        int amplifier;
        int duration;
        boolean infinite;

        FakeEffect(String name, int amplifier, int duration, boolean infinite) {
            this.name = name;
            this.amplifier = amplifier;
            this.duration = duration;
            this.infinite = infinite;
        }
    }

    private static final class CountingAdapter implements EffectAdapter<FakeEffect> {
        int nameMeasures;
        int durationMeasures;
        int charWidth = 6;

        @Override
        public int amplifier(FakeEffect effect) {
            return effect.amplifier;
        }

        @Override
        public int duration(FakeEffect effect) {
            return effect.duration;
        }

        @Override
        public boolean isInfiniteDuration(FakeEffect effect) {
            return effect.infinite;
        }

        @Override
        public int measureNameWidth(FakeEffect effect) {
            nameMeasures++;
            String label = effect.name;
            if (effect.amplifier >= 1 && effect.amplifier <= 9) {
                label = label + " " + (effect.amplifier + 1);
            }
            return label.length() * charWidth;
        }

        @Override
        public int measureDurationWidth(FakeEffect effect, float tickrate) {
            durationMeasures++;
            if (effect.infinite) return 3 * charWidth;
            int seconds = BundlePanelEffectsCache.displayedSeconds(effect.duration, tickrate, false);
            int minutes = seconds / 60;
            int rem = seconds % 60;
            int hours = minutes / 60;
            minutes %= 60;
            String formatted = hours > 0
                    ? String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, rem)
                    : String.format(Locale.ROOT, "%02d:%02d", minutes, rem);
            return formatted.length() * charWidth;
        }
    }

    private static int legacyEffectsWidth(
            CountingAdapter adapter, Map<String, FakeEffect> activeEffects, float tickrate,
            int screenWidth, int left, int imageWidth) {
        int available = screenWidth - left - imageWidth - 2;
        if (available < 32) return 0;
        int maxWidth = available >= 120 ? available - 7 : 32;
        int result = 0;
        for (FakeEffect effect : activeEffects.values()) {
            int raw = 39 + Math.max(adapter.measureNameWidth(effect), adapter.measureDurationWidth(effect, tickrate));
            result = Math.max(result, Math.min(maxWidth, raw) + 7);
        }
        return result;
    }

    @Test
    void skipsFormattingWhenEmptyNarrowOrCompactAndMatchesLegacyFormula() {
        CountingAdapter adapter = new CountingAdapter();
        BundlePanelEffectsCache<String, FakeEffect> cache = new BundlePanelEffectsCache<>(adapter);
        Map<String, FakeEffect> empty = Map.of();

        assertEquals(0, cache.effectsWidth(LEVEL_A, PLAYER_A, 1L, FONT_A, LANG_A, 20.0f, empty, 640, 232, 176));
        assertFalse(BundlePanelEffectsCache.hasVisibleEffects(640, 232, 176, empty));

        Map<String, FakeEffect> effects = new LinkedHashMap<>();
        effects.put("speed", new FakeEffect("Speed", 1, 3600, false));
        effects.put("hero", new FakeEffect("Hero of the Village", 4, 72000, false));

        // available = 410 - 201 - 176 - 2 = 31 (< 32)
        assertEquals(0, cache.effectsWidth(LEVEL_A, PLAYER_A, 1L, FONT_A, LANG_A, 20.0f, effects, 410, 201, 176));
        assertFalse(BundlePanelEffectsCache.hasVisibleEffects(410, 201, 176, effects));
        assertEquals(0, adapter.nameMeasures);
        assertEquals(0, adapter.durationMeasures);

        // available = 410 - 200 - 176 - 2 = 32 (compact mode, < 120 -> always 39 without measuring)
        assertEquals(39, cache.effectsWidth(LEVEL_A, PLAYER_A, 1L, FONT_A, LANG_A, 20.0f, effects, 410, 200, 176));
        assertTrue(BundlePanelEffectsCache.hasVisibleEffects(410, 200, 176, effects));
        assertEquals(0, adapter.nameMeasures);
        assertEquals(0, adapter.durationMeasures);

        // available = 497 - 200 - 176 - 2 = 119 (still compact mode)
        assertEquals(39, cache.effectsWidth(LEVEL_A, PLAYER_A, 1L, FONT_A, LANG_A, 20.0f, effects, 497, 200, 176));
        assertEquals(0, adapter.nameMeasures);
        assertEquals(0, adapter.durationMeasures);

        // Full mode: available = 640 - 232 - 176 - 2 = 230
        CountingAdapter oracle = new CountingAdapter();
        int expectedFull = legacyEffectsWidth(oracle, effects, 20.0f, 640, 232, 176);
        assertEquals(expectedFull, cache.effectsWidth(LEVEL_A, PLAYER_A, 1L, FONT_A, LANG_A, 20.0f, effects, 640, 232, 176));
        assertEquals(2, adapter.nameMeasures);
        assertEquals(2, adapter.durationMeasures);
    }

    @Test
    void cachesAcrossRepeatedFramesAndMultipleLeftProbesInTheSameFrame() {
        CountingAdapter adapter = new CountingAdapter();
        BundlePanelEffectsCache<String, FakeEffect> cache = new BundlePanelEffectsCache<>(adapter);
        Map<String, FakeEffect> effects = new LinkedHashMap<>();
        effects.put("speed", new FakeEffect("Speed", 1, 3600, false));
        effects.put("hero", new FakeEffect("Hero of the Village", 4, 72000, false));

        CountingAdapter oracle = new CountingAdapter();
        int expectedBase = legacyEffectsWidth(oracle, effects, 20.0f, 640, 232, 176);
        int expectedShifted = legacyEffectsWidth(oracle, effects, 20.0f, 640, 320, 176);
        assertNotEquals(expectedBase, expectedShifted, "Shifted position should clamp narrower than base");

        // Probe base and shifted left in the same frame: effects are formatted/measured ONLY ONCE.
        assertEquals(expectedBase, cache.effectsWidth(LEVEL_A, PLAYER_A, 10L, FONT_A, LANG_A, 20.0f, effects, 640, 232, 176));
        assertEquals(expectedShifted, cache.effectsWidth(LEVEL_A, PLAYER_A, 10L, FONT_A, LANG_A, 20.0f, effects, 640, 320, 176));
        assertEquals(2, adapter.nameMeasures);
        assertEquals(2, adapter.durationMeasures);

        // Subsequent unchanged frames on the same tick do zero measurements.
        for (int frame = 0; frame < 50; frame++) {
            assertEquals(expectedShifted, cache.effectsWidth(LEVEL_A, PLAYER_A, 10L, FONT_A, LANG_A, 20.0f, effects, 640, 320, 176));
        }
        assertEquals(2, adapter.nameMeasures);
        assertEquals(2, adapter.durationMeasures);
    }

    @Test
    void reusesCacheAcrossTicksUntilDisplayedSecondRollsOverOrEffectsOrContextChange() {
        CountingAdapter adapter = new CountingAdapter();
        BundlePanelEffectsCache<String, FakeEffect> cache = new BundlePanelEffectsCache<>(adapter);
        FakeEffect speed = new FakeEffect("Speed", 0, 1200, false); // 01:00 (60s)
        Map<String, FakeEffect> effects = new LinkedHashMap<>();
        effects.put("speed", speed);

        int w0 = cache.effectsWidth(LEVEL_A, PLAYER_A, 1L, FONT_A, LANG_A, 20.0f, effects, 640, 200, 176);
        assertEquals(1, adapter.nameMeasures);

        // Displayed second changes: 1200 (60s) -> 1199 (59s)
        speed.duration = 1199;
        cache.effectsWidth(LEVEL_A, PLAYER_A, 2L, FONT_A, LANG_A, 20.0f, effects, 640, 200, 176);
        assertEquals(2, adapter.nameMeasures);

        // Next 19 ticks remain in second 59 -> zero re-measurements
        for (int t = 1; t < 20; t++) {
            speed.duration = 1199 - t;
            cache.effectsWidth(LEVEL_A, PLAYER_A, 2L + t, FONT_A, LANG_A, 20.0f, effects, 640, 200, 176);
        }
        assertEquals(2, adapter.nameMeasures);

        // Mid-tick in-place amplifier upgrade invalidates immediately
        speed.amplifier = 1;
        int wUpgraded = cache.effectsWidth(LEVEL_A, PLAYER_A, 21L, FONT_A, LANG_A, 20.0f, effects, 640, 200, 176);
        assertTrue(wUpgraded > w0);
        assertEquals(3, adapter.nameMeasures);

        // Mid-tick infinite toggle invalidates immediately
        speed.infinite = true;
        cache.effectsWidth(LEVEL_A, PLAYER_A, 21L, FONT_A, LANG_A, 20.0f, effects, 640, 200, 176);
        assertEquals(4, adapter.nameMeasures);

        // Same-size map replacement invalidates immediately
        effects.clear();
        effects.put("haste", new FakeEffect("Haste", 0, 600, false));
        cache.effectsWidth(LEVEL_A, PLAYER_A, 21L, FONT_A, LANG_A, 20.0f, effects, 640, 200, 176);
        assertEquals(5, adapter.nameMeasures);

        // Context invalidations: font, language, tickrate, level, player, reset
        cache.effectsWidth(LEVEL_A, PLAYER_A, 21L, FONT_B, LANG_A, 20.0f, effects, 640, 200, 176);
        assertEquals(6, adapter.nameMeasures);
        cache.effectsWidth(LEVEL_A, PLAYER_A, 21L, FONT_B, LANG_B, 20.0f, effects, 640, 200, 176);
        assertEquals(7, adapter.nameMeasures);
        cache.effectsWidth(LEVEL_A, PLAYER_A, 21L, FONT_B, LANG_B, 40.0f, effects, 640, 200, 176);
        assertEquals(8, adapter.nameMeasures);
        cache.effectsWidth(LEVEL_B, PLAYER_A, 21L, FONT_B, LANG_B, 40.0f, effects, 640, 200, 176);
        assertEquals(9, adapter.nameMeasures);
        cache.effectsWidth(LEVEL_B, PLAYER_B, 21L, FONT_B, LANG_B, 40.0f, effects, 640, 200, 176);
        assertEquals(10, adapter.nameMeasures);

        cache.reset();
        cache.effectsWidth(LEVEL_B, PLAYER_B, 21L, FONT_B, LANG_B, 40.0f, effects, 640, 200, 176);
        assertEquals(11, adapter.nameMeasures);
    }

    @Test
    void displayedSecondsHandlesNonPositiveAndNonFiniteTickrateSafely() {
        assertEquals(Integer.MIN_VALUE, BundlePanelEffectsCache.displayedSeconds(100, 20.0f, true));
        assertEquals(5, BundlePanelEffectsCache.displayedSeconds(100, 20.0f, false));
        assertEquals(4, BundlePanelEffectsCache.displayedSeconds(99, 20.0f, false));
        assertEquals(100, BundlePanelEffectsCache.displayedSeconds(100, 0.0f, false));
        assertEquals(100, BundlePanelEffectsCache.displayedSeconds(100, -20.0f, false));
        assertEquals(100, BundlePanelEffectsCache.displayedSeconds(100, Float.NaN, false));
        assertEquals(100, BundlePanelEffectsCache.displayedSeconds(100, Float.POSITIVE_INFINITY, false));
        assertEquals(100, BundlePanelEffectsCache.displayedSeconds(100, Float.NEGATIVE_INFINITY, false));
    }

    @Test
    void sessionPrimitiveLayoutOverloadsMatchLayoutInputOverloads() {
        BundlePanelSession session = new BundlePanelSession(
                new BundlePanelSession.MenuAdapter() {
                    @Override public BundlePanelSession.Snapshot read() {
                        return new BundlePanelSession.Snapshot(1, 0, true, BundlePanelSession.Stack.EMPTY, java.util.List.of());
                    }
                    @Override public void select(int slot, int index) {}
                    @Override public void click(int slot, int button) {}
                    @Override public int capacity(int slot, BundlePanelSession.Item item) { return 0; }
                },
                View.MERGED,
                true);

        int[] widths = {320, 427, 640, 800};
        boolean[] bools = {false, true};
        int[] effectsWidths = {0, 39, 120};
        for (int width : widths) {
            for (boolean book : bools) {
                for (int ew : effectsWidths) {
                    int base = book ? 177 + (width - 176 - 200) / 2 : (width - 176) / 2;
                    LayoutInput input = new LayoutInput(width, 300, base, 60, 176, book, ew);
                    for (boolean expanded : bools) {
                        assertEquals(
                                session.inventoryLeft(input, expanded),
                                session.inventoryLeft(width, base, 176, book, ew > 0, expanded));
                    }
                    Layout expected = session.layout(input);
                    Layout actual = session.layout(width, 300, base, 60, 176, book, ew);
                    assertEquals(expected, actual);
                    assertEquals(expected.placement() == BundlePanelSession.Placement.LEFT,
                            session.fitsLeft(width, base, book));
                }
            }
        }
    }
}
