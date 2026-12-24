package com.euphony.better_client.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Caches sorted, pre-resolved visible potion bar entries and tracks per-effect max durations
 * without per-frame collection, string, or comparator allocations.
 */
public final class PotionBarCache<K, E, I, S> {
    public interface EffectAdapter<K, E, I, S> {
        boolean showIcon(E effect);

        boolean isAmbient(E effect);

        boolean isInfiniteDuration(E effect);

        int duration(E effect);

        int amplifier(E effect);

        I id(K key, E effect);

        String namespace(I id);

        String path(I id);

        S sprite(K key, E effect);

        int barColor(K key, E effect);
    }

    public record VisibleEntry<K, E, I, S>(
            K key,
            E effect,
            I id,
            int amplifier,
            S sprite,
            int barColor,
            int maxDuration,
            boolean infiniteDuration) {

        public float progress(int currentDuration) {
            if (infiniteDuration) {
                return 1.0F;
            }
            if (maxDuration <= 0) {
                return 0.0F;
            }
            return Math.clamp((float) currentDuration / maxDuration, 0.0F, 1.0F);
        }
    }

    private static final class MaxDurationEntry {
        int maxDuration;
        int generation;

        MaxDurationEntry(int maxDuration, int generation) {
            this.maxDuration = maxDuration;
            this.generation = generation;
        }
    }

    private static final class MaxDurationKey<I> {
        I id;
        int amplifier;
        int hash;

        MaxDurationKey(I id, int amplifier) {
            set(id, amplifier);
        }

        void set(I id, int amplifier) {
            this.id = id;
            this.amplifier = amplifier;
            this.hash = 31 * Objects.hashCode(id) + amplifier;
        }

        void clear() {
            this.id = null;
            this.amplifier = 0;
            this.hash = 0;
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            return other instanceof MaxDurationKey<?> key
                    && amplifier == key.amplifier
                    && Objects.equals(id, key.id);
        }
    }

    private static final Object[] EMPTY_OBJECTS = new Object[0];
    private static final int[] EMPTY_INTS = new int[0];
    private static final boolean[] EMPTY_BOOLEANS = new boolean[0];

    private final EffectAdapter<K, E, I, S> adapter;
    private final Comparator<VisibleEntry<K, E, I, S>> entryComparator = this::compareEntries;
    private final Map<MaxDurationKey<I>, MaxDurationEntry> maxDurations = new HashMap<>();
    private final MaxDurationKey<I> lookupKey = new MaxDurationKey<>(null, 0);
    private final ArrayList<VisibleEntry<K, E, I, S>> visibleBuffer = new ArrayList<>();

    private Object lastLevel;
    private Object lastPlayer;
    private UUID lastPlayerId;

    private boolean hasSnapshot;
    private boolean cachedHideAmbientHud;
    private int cachedMaxEffects;
    private List<VisibleEntry<K, E, I, S>> cachedVisible = List.of();

    private int trackedCount;
    private Object[] trackedKeys = EMPTY_OBJECTS;
    private Object[] trackedEffects = EMPTY_OBJECTS;
    private int[] trackedAmplifiers = EMPTY_INTS;
    private boolean[] trackedAmbient = EMPTY_BOOLEANS;
    private boolean[] trackedShowIcon = EMPTY_BOOLEANS;
    private boolean[] trackedInfinite = EMPTY_BOOLEANS;
    private boolean[] trackedVisibleFinite = EMPTY_BOOLEANS;
    private int[] trackedMaxDurations = EMPTY_INTS;

    private int generation;

    public PotionBarCache(EffectAdapter<K, E, I, S> adapter) {
        this.adapter = Objects.requireNonNull(adapter, "adapter");
    }

    public List<VisibleEntry<K, E, I, S>> getVisibleEntries(
            Object level,
            Object player,
            UUID playerId,
            Map<K, E> activeEffects,
            boolean hideAmbientHud,
            int maxEffects) {
        updateContext(level, player, playerId);

        int normalizedMaxEffects = Math.max(0, maxEffects);
        if (activeEffects == null || activeEffects.isEmpty()) {
            if (!maxDurations.isEmpty() || trackedCount != 0 || !cachedVisible.isEmpty() || !hasSnapshot) {
                maxDurations.clear();
                invalidateSnapshot();
                cachedHideAmbientHud = hideAmbientHud;
                cachedMaxEffects = normalizedMaxEffects;
                hasSnapshot = true;
            }
            return List.of();
        }

        if (isSnapshotValid(activeEffects, hideAmbientHud, normalizedMaxEffects)) {
            return cachedVisible;
        }

        rebuild(activeEffects, hideAmbientHud, normalizedMaxEffects);
        return cachedVisible;
    }

    public void reset() {
        maxDurations.clear();
        invalidateSnapshot();
        visibleBuffer.clear();
        lastLevel = null;
        lastPlayer = null;
        lastPlayerId = null;
    }

    private static int compareIds(String leftNamespace, String leftPath, String rightNamespace, String rightPath) {
        if (leftNamespace != rightNamespace) {
            int namespaceCompare = leftNamespace.compareTo(rightNamespace);
            if (namespaceCompare != 0) {
                return namespaceCompare;
            }
        }
        return leftPath.compareTo(rightPath);
    }

    private void updateContext(Object level, Object player, UUID playerId) {
        if (level != lastLevel || !Objects.equals(playerId, lastPlayerId)) {
            maxDurations.clear();
            invalidateSnapshot();
            lastLevel = level;
            lastPlayer = player;
            lastPlayerId = playerId;
        } else if (player != lastPlayer) {
            invalidateSnapshot();
            lastPlayer = player;
        }
    }

    private void invalidateSnapshot() {
        clearTrackedEntries();
        cachedVisible = List.of();
        hasSnapshot = false;
    }

    private boolean isSnapshotValid(Map<K, E> activeEffects, boolean hideAmbientHud, int normalizedMaxEffects) {
        if (!hasSnapshot
                || cachedHideAmbientHud != hideAmbientHud
                || cachedMaxEffects != normalizedMaxEffects
                || activeEffects.size() != trackedCount) {
            return false;
        }

        for (int i = 0; i < trackedCount; i++) {
            @SuppressWarnings("unchecked")
            K key = (K) trackedKeys[i];
            E current = activeEffects.get(key);
            if (current != trackedEffects[i]) {
                return false;
            }
            if (adapter.amplifier(current) != trackedAmplifiers[i]
                    || adapter.isAmbient(current) != trackedAmbient[i]
                    || adapter.showIcon(current) != trackedShowIcon[i]
                    || adapter.isInfiniteDuration(current) != trackedInfinite[i]) {
                return false;
            }
            if (trackedVisibleFinite[i] && adapter.duration(current) > trackedMaxDurations[i]) {
                return false;
            }
        }
        return true;
    }

    private void rebuild(Map<K, E> activeEffects, boolean hideAmbientHud, int normalizedMaxEffects) {
        int rawCount = activeEffects.size();
        ensureTrackedCapacity(rawCount);
        int previousTrackedCount = trackedCount;
        int currentGeneration = nextGeneration();

        visibleBuffer.clear();
        int trackedIndex = 0;
        int visibleCount = 0;
        int stampedMaxDurations = 0;

        for (Map.Entry<K, E> mapEntry : activeEffects.entrySet()) {
            K key = mapEntry.getKey();
            E effect = mapEntry.getValue();
            if (effect == null) {
                continue;
            }

            boolean showIcon = adapter.showIcon(effect);
            boolean ambient = adapter.isAmbient(effect);
            boolean infinite = adapter.isInfiniteDuration(effect);
            int amplifier = adapter.amplifier(effect);

            trackedKeys[trackedIndex] = key;
            trackedEffects[trackedIndex] = effect;
            trackedAmplifiers[trackedIndex] = amplifier;
            trackedAmbient[trackedIndex] = ambient;
            trackedShowIcon[trackedIndex] = showIcon;
            trackedInfinite[trackedIndex] = infinite;

            boolean visible = showIcon && !(hideAmbientHud && ambient);
            if (!visible) {
                trackedVisibleFinite[trackedIndex] = false;
                trackedMaxDurations[trackedIndex] = 0;
                trackedIndex++;
                continue;
            }

            I id = adapter.id(key, effect);
            int maxDuration = 0;
            if (!infinite) {
                int duration = adapter.duration(effect);
                lookupKey.set(id, amplifier);
                MaxDurationEntry maxEntry = maxDurations.get(lookupKey);
                lookupKey.clear();

                if (maxEntry == null) {
                    maxEntry = new MaxDurationEntry(duration, currentGeneration);
                    maxDurations.put(new MaxDurationKey<>(id, amplifier), maxEntry);
                    stampedMaxDurations++;
                } else {
                    if (duration > maxEntry.maxDuration) {
                        maxEntry.maxDuration = duration;
                    }
                    if (maxEntry.generation != currentGeneration) {
                        maxEntry.generation = currentGeneration;
                        stampedMaxDurations++;
                    }
                }
                maxDuration = maxEntry.maxDuration;
                trackedVisibleFinite[trackedIndex] = true;
                trackedMaxDurations[trackedIndex] = maxDuration;
            } else {
                trackedVisibleFinite[trackedIndex] = false;
                trackedMaxDurations[trackedIndex] = 0;
            }
            trackedIndex++;

            visibleCount++;
            if (visibleCount <= normalizedMaxEffects) {
                S sprite = adapter.sprite(key, effect);
                int barColor = adapter.barColor(key, effect);
                visibleBuffer.add(
                        new VisibleEntry<>(key, effect, id, amplifier, sprite, barColor, maxDuration, infinite));
            } else if (visibleCount == normalizedMaxEffects + 1) {
                visibleBuffer.clear();
            }
        }

        if (trackedIndex < previousTrackedCount) {
            Arrays.fill(trackedKeys, trackedIndex, previousTrackedCount, null);
            Arrays.fill(trackedEffects, trackedIndex, previousTrackedCount, null);
        }
        trackedCount = trackedIndex;

        if (maxDurations.size() > stampedMaxDurations) {
            Iterator<MaxDurationEntry> iterator = maxDurations.values().iterator();
            while (iterator.hasNext()) {
                if (iterator.next().generation != currentGeneration) {
                    iterator.remove();
                }
            }
        }

        if (visibleCount == 0 || visibleCount > normalizedMaxEffects) {
            cachedVisible = List.of();
        } else {
            if (visibleBuffer.size() > 1) {
                visibleBuffer.sort(entryComparator);
            }
            cachedVisible = List.copyOf(visibleBuffer);
            visibleBuffer.clear();
        }

        cachedHideAmbientHud = hideAmbientHud;
        cachedMaxEffects = normalizedMaxEffects;
        hasSnapshot = true;
    }

    private int nextGeneration() {
        generation++;
        if (generation == 0) {
            for (MaxDurationEntry entry : maxDurations.values()) {
                entry.generation = 0;
            }
            generation = 1;
        }
        return generation;
    }

    private void ensureTrackedCapacity(int required) {
        if (trackedKeys.length >= required) {
            return;
        }
        int newCapacity = Math.max(required, Math.max(4, trackedKeys.length * 2));
        trackedKeys = Arrays.copyOf(trackedKeys, newCapacity);
        trackedEffects = Arrays.copyOf(trackedEffects, newCapacity);
        trackedAmplifiers = Arrays.copyOf(trackedAmplifiers, newCapacity);
        trackedAmbient = Arrays.copyOf(trackedAmbient, newCapacity);
        trackedShowIcon = Arrays.copyOf(trackedShowIcon, newCapacity);
        trackedInfinite = Arrays.copyOf(trackedInfinite, newCapacity);
        trackedVisibleFinite = Arrays.copyOf(trackedVisibleFinite, newCapacity);
        trackedMaxDurations = Arrays.copyOf(trackedMaxDurations, newCapacity);
    }

    private void clearTrackedEntries() {
        if (trackedCount > 0) {
            Arrays.fill(trackedKeys, 0, trackedCount, null);
            Arrays.fill(trackedEffects, 0, trackedCount, null);
            trackedCount = 0;
        }
    }

    private int compareEntries(VisibleEntry<K, E, I, S> left, VisibleEntry<K, E, I, S> right) {
        int idCompare = compareIds(
                adapter.namespace(left.id()),
                adapter.path(left.id()),
                adapter.namespace(right.id()),
                adapter.path(right.id()));
        if (idCompare != 0) {
            return idCompare;
        }
        return Integer.compare(left.amplifier(), right.amplifier());
    }
}
