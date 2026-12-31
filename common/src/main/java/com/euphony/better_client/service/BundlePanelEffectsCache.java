package com.euphony.better_client.service;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;

/**
 * Caches inventory status-effect width calculations across frames, ticks, and left-position probes.
 *
 * <p>Because {@code max_e(min(maxWidth, raw_e) + 7) == min(maxWidth, max_e(raw_e)) + 7},
 * the formatted/measured maximum effect content width is independent of {@code left} and
 * {@code screenWidth}, so probing multiple horizontal positions in the same frame never
 * formats or measures effects twice.
 */
public final class BundlePanelEffectsCache<K, E> {
    public interface EffectAdapter<E> {
        int amplifier(E effect);

        int duration(E effect);

        boolean isInfiniteDuration(E effect);

        int measureNameWidth(E effect);

        int measureDurationWidth(E effect, float tickrate);
    }

    private static final int MIN_VISIBLE_WIDTH = 32;
    private static final int FULL_WIDTH_THRESHOLD = 120;
    private static final int COMPACT_RESULT_WIDTH = 39;
    private static final int BASE_CONTENT_WIDTH = 39;
    private static final int RIGHT_MARGIN = 7;

    private static final Object[] EMPTY_OBJECTS = new Object[0];
    private static final int[] EMPTY_INTS = new int[0];
    private static final boolean[] EMPTY_BOOLEANS = new boolean[0];

    private final EffectAdapter<E> adapter;

    private Object cachedLevel;
    private Object cachedPlayer;
    private Object cachedFont;
    private Object cachedLanguage;
    private int cachedTickrateBits;
    private long cachedTick;

    private boolean hasContentSnapshot;
    private int cachedMaxContentWidth;

    private boolean hasGeometryResult;
    private int cachedScreenWidth;
    private int cachedLeft;
    private int cachedImageWidth;
    private int cachedResult;

    private int trackedCount;
    private Object[] trackedKeys = EMPTY_OBJECTS;
    private Object[] trackedEffects = EMPTY_OBJECTS;
    private int[] trackedAmplifiers = EMPTY_INTS;
    private boolean[] trackedInfinite = EMPTY_BOOLEANS;
    private int[] trackedSeconds = EMPTY_INTS;

    public BundlePanelEffectsCache(EffectAdapter<E> adapter) {
        this.adapter = Objects.requireNonNull(adapter, "adapter");
    }

    public static boolean hasVisibleEffects(int screenWidth, int left, int imageWidth, Map<?, ?> activeEffects) {
        if (activeEffects == null || activeEffects.isEmpty()) return false;
        return screenWidth - left - imageWidth - 2 >= MIN_VISIBLE_WIDTH;
    }

    public static int displayedSeconds(int duration, float tickrate, boolean infinite) {
        if (infinite) return Integer.MIN_VALUE;
        if (tickrate <= 0.0F || !Float.isFinite(tickrate)) return duration;
        float scaled = (float) duration / tickrate;
        int floored = (int) scaled;
        return scaled < (float) floored ? floored - 1 : floored;
    }

    public int effectsWidth(
            Object level,
            Object player,
            long tick,
            Object fontKey,
            Object languageKey,
            float tickrate,
            Map<K, E> activeEffects,
            int screenWidth,
            int left,
            int imageWidth) {
        if (level == null || player == null || activeEffects == null || activeEffects.isEmpty()) {
            if (hasContentSnapshot || hasGeometryResult || cachedLevel != null || cachedPlayer != null) {
                reset();
            }
            return 0;
        }

        int available = screenWidth - left - imageWidth - 2;
        if (available < MIN_VISIBLE_WIDTH) {
            if (level != cachedLevel || player != cachedPlayer) {
                reset();
            }
            return 0;
        }
        if (available < FULL_WIDTH_THRESHOLD) {
            if (level != cachedLevel || player != cachedPlayer) {
                reset();
            }
            return hasAnyNonNullEffect(activeEffects) ? COMPACT_RESULT_WIDTH : 0;
        }

        int maxWidth = available - RIGHT_MARGIN;
        int tickrateBits = Float.floatToIntBits(tickrate);
        boolean contextMatches = level == cachedLevel
                && player == cachedPlayer
                && fontKey == cachedFont
                && languageKey == cachedLanguage
                && tickrateBits == cachedTickrateBits;

        if (contextMatches && hasContentSnapshot && isEffectsSnapshotValid(activeEffects, tickrate)) {
            if (tick == cachedTick
                    && hasGeometryResult
                    && cachedScreenWidth == screenWidth
                    && cachedLeft == left
                    && cachedImageWidth == imageWidth) {
                return cachedResult;
            }
            cachedTick = tick;
            return storeGeometryResult(screenWidth, left, imageWidth, resolveWidth(maxWidth, cachedMaxContentWidth));
        }

        rebuild(level, player, tick, fontKey, languageKey, tickrate, tickrateBits, activeEffects);
        return storeGeometryResult(screenWidth, left, imageWidth, resolveWidth(maxWidth, cachedMaxContentWidth));
    }

    public void reset() {
        clearTracked();
        cachedLevel = null;
        cachedPlayer = null;
        cachedFont = null;
        cachedLanguage = null;
        cachedTickrateBits = 0;
        cachedTick = 0L;
        hasContentSnapshot = false;
        cachedMaxContentWidth = 0;
        hasGeometryResult = false;
        cachedResult = 0;
    }

    private boolean hasAnyNonNullEffect(Map<K, E> activeEffects) {
        if (hasContentSnapshot && trackedCount > 0 && activeEffects.size() == trackedCount) {
            @SuppressWarnings("unchecked")
            K firstKey = (K) trackedKeys[0];
            if (activeEffects.get(firstKey) != null) return true;
        }
        for (E effect : activeEffects.values()) {
            if (effect != null) return true;
        }
        return false;
    }

    private boolean isEffectsSnapshotValid(Map<K, E> activeEffects, float tickrate) {
        if (activeEffects.size() != trackedCount) {
            return false;
        }
        for (int i = 0; i < trackedCount; i++) {
            @SuppressWarnings("unchecked")
            K key = (K) trackedKeys[i];
            E current = activeEffects.get(key);
            if (current != trackedEffects[i]) {
                return false;
            }
            if (adapter.amplifier(current) != trackedAmplifiers[i]) {
                return false;
            }
            boolean infinite = adapter.isInfiniteDuration(current);
            if (infinite != trackedInfinite[i]) {
                return false;
            }
            if (!infinite && displayedSeconds(adapter.duration(current), tickrate, false) != trackedSeconds[i]) {
                return false;
            }
        }
        return true;
    }

    private void rebuild(
            Object level,
            Object player,
            long tick,
            Object fontKey,
            Object languageKey,
            float tickrate,
            int tickrateBits,
            Map<K, E> activeEffects) {
        int rawCount = activeEffects.size();
        ensureCapacity(rawCount);
        int previousCount = trackedCount;
        int index = 0;
        int maxContent = 0;

        for (Map.Entry<K, E> entry : activeEffects.entrySet()) {
            E effect = entry.getValue();
            if (effect == null) continue;
            int amplifier = adapter.amplifier(effect);
            boolean infinite = adapter.isInfiniteDuration(effect);
            int seconds = displayedSeconds(adapter.duration(effect), tickrate, infinite);
            trackedKeys[index] = entry.getKey();
            trackedEffects[index] = effect;
            trackedAmplifiers[index] = amplifier;
            trackedInfinite[index] = infinite;
            trackedSeconds[index] = seconds;
            index++;

            int nameWidth = adapter.measureNameWidth(effect);
            int durationWidth = adapter.measureDurationWidth(effect, tickrate);
            maxContent = Math.max(maxContent, BASE_CONTENT_WIDTH + Math.max(0, Math.max(nameWidth, durationWidth)));
        }

        for (int i = index; i < previousCount; i++) {
            trackedKeys[i] = null;
            trackedEffects[i] = null;
        }
        trackedCount = index;

        cachedLevel = level;
        cachedPlayer = player;
        cachedFont = fontKey;
        cachedLanguage = languageKey;
        cachedTickrateBits = tickrateBits;
        cachedTick = tick;
        cachedMaxContentWidth = maxContent;
        hasContentSnapshot = true;
    }

    private int storeGeometryResult(int screenWidth, int left, int imageWidth, int result) {
        cachedScreenWidth = screenWidth;
        cachedLeft = left;
        cachedImageWidth = imageWidth;
        cachedResult = result;
        hasGeometryResult = true;
        return result;
    }

    private static int resolveWidth(int maxWidth, int maxContentWidth) {
        return maxContentWidth <= 0 ? 0 : Math.min(maxWidth, maxContentWidth) + RIGHT_MARGIN;
    }

    private void ensureCapacity(int required) {
        if (trackedKeys.length >= required) return;
        int next = Math.max(4, Math.max(trackedKeys.length * 2, required));
        trackedKeys = Arrays.copyOf(trackedKeys, next);
        trackedEffects = Arrays.copyOf(trackedEffects, next);
        trackedAmplifiers = Arrays.copyOf(trackedAmplifiers, next);
        trackedInfinite = Arrays.copyOf(trackedInfinite, next);
        trackedSeconds = Arrays.copyOf(trackedSeconds, next);
    }

    private void clearTracked() {
        for (int i = 0; i < trackedCount; i++) {
            trackedKeys[i] = null;
            trackedEffects[i] = null;
        }
        trackedCount = 0;
    }
}
