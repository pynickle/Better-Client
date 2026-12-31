package com.euphony.better_client.service;

import com.euphony.better_client.service.BundlePanelEffectsCache.EffectAdapter;
import com.euphony.better_client.service.BundlePanelSlotCache.MenuSource;
import com.euphony.better_client.service.BundlePanelSlotCache.StackAdapter;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongSupplier;

import static com.euphony.better_client.service.BundlePanelSession.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Repeatable performance verification for bundle panel per-frame update and snapshot work
 * across both carried-bundle and no-bundle survival inventory states.
 */
class BundlePanelPerformanceTest {
    private static final Object LEVEL = new Object();
    private static final Object PLAYER = new Object();
    private static final Object FONT = new Object();
    private static final Object LANGUAGE = new Object();
    private static final int INVENTORY_SLOTS = 46;
    private static final int SCREEN_WIDTH = 800;
    private static final int SCREEN_HEIGHT = 450;
    private static final int IMAGE_WIDTH = 176;
    private static final int TOP_POS = 142;

    private static final class BenchEffect {
        final String name;
        final int amplifier;
        int duration;
        final boolean infinite;

        BenchEffect(String name, int amplifier, int duration, boolean infinite) {
            this.name = name;
            this.amplifier = amplifier;
            this.duration = duration;
            this.infinite = infinite;
        }
    }

    private static final class BenchBundleContents {
        final List<BenchStack> items;
        final int selected;

        BenchBundleContents(List<BenchStack> items, int selected) {
            this.items = List.copyOf(items);
            this.selected = selected;
        }

        @Override
        public boolean equals(Object other) {
            return this == other || other instanceof BenchBundleContents c && items.equals(c.items);
        }

        @Override
        public int hashCode() {
            return items.hashCode();
        }
    }

    private static final class BenchStack {
        static final BenchStack EMPTY = new BenchStack("", 0, false);

        final String id;
        int count;
        final boolean bundle;
        Map<String, Object> components;
        boolean copyOnWrite;

        BenchStack(String id, int count, boolean bundle) {
            this(id, count, bundle, new LinkedHashMap<>(), true);
        }

        private BenchStack(String id, int count, boolean bundle, Map<String, Object> components, boolean copyOnWrite) {
            this.id = id;
            this.count = count;
            this.bundle = bundle;
            this.components = components;
            this.copyOnWrite = copyOnWrite;
        }

        boolean isEmpty() {
            return this == EMPTY || count <= 0 || id.isEmpty();
        }

        void setComponent(String key, Object value) {
            if (copyOnWrite) {
                components = new LinkedHashMap<>(components);
                copyOnWrite = false;
            }
            components.put(key, value);
        }

        BenchBundleContents bundleContents() {
            return (BenchBundleContents) components.get("bundle_contents");
        }

        BenchStack copyWithCount(int newCount) {
            if (isEmpty()) return EMPTY;
            this.copyOnWrite = true;
            return new BenchStack(id, newCount, bundle, this.components, true);
        }

        static boolean isSameItemSameComponents(BenchStack a, BenchStack b) {
            if (a.isEmpty() && b.isEmpty()) return true;
            if (!a.id.equals(b.id) || a.components.size() != b.components.size()) return false;
            for (Map.Entry<String, Object> entry : a.components.entrySet()) {
                if (!Objects.equals(entry.getValue(), b.components.get(entry.getKey()))) return false;
            }
            return true;
        }
    }

    private static final EffectAdapter<BenchEffect> EFFECT_ADAPTER = new EffectAdapter<>() {
        @Override public int amplifier(BenchEffect effect) { return effect.amplifier; }
        @Override public int duration(BenchEffect effect) { return effect.duration; }
        @Override public boolean isInfiniteDuration(BenchEffect effect) { return effect.infinite; }

        @Override
        public int measureNameWidth(BenchEffect effect) {
            String name = effect.name;
            if (effect.amplifier >= 1 && effect.amplifier <= 9) {
                name = name + " " + romanLevel(effect.amplifier + 1);
            }
            return measureTextWidth(name);
        }

        @Override
        public int measureDurationWidth(BenchEffect effect, float tickrate) {
            if (effect.infinite) return measureTextWidth("∞");
            int seconds = BundlePanelEffectsCache.displayedSeconds(effect.duration, tickrate, false);
            int minutes = seconds / 60;
            int rem = seconds % 60;
            int hours = minutes / 60;
            minutes %= 60;
            String text = hours > 0
                    ? String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, rem)
                    : String.format(Locale.ROOT, "%02d:%02d", minutes, rem);
            return measureTextWidth(text);
        }
    };

    private static final StackAdapter<BenchStack, BenchBundleContents> STACK_ADAPTER = new StackAdapter<>() {
        @Override public boolean isEmpty(BenchStack stack) { return stack == null || stack.isEmpty(); }
        @Override public int count(BenchStack stack) { return stack.count; }

        @Override
        public Object captureComponentToken(BenchStack stack) {
            stack.copyOnWrite = true;
            return stack.components;
        }

        @Override
        public boolean matchesComponentToken(BenchStack stack, Object token) {
            return token != null && stack.copyOnWrite && stack.components == token;
        }

        @Override public BenchBundleContents bundleContents(BenchStack stack) { return stack.bundleContents(); }
        @Override public int selectedIndex(BenchBundleContents contents) { return contents == null ? -1 : contents.selected; }
        @Override public boolean isSameItemSameComponents(BenchStack a, BenchStack b) {
            return BenchStack.isSameItemSameComponents(a, b);
        }

        @Override
        public Stack describe(BenchStack stack) {
            if (stack.isEmpty()) return Stack.EMPTY;
            BenchStack sample = stack.copyWithCount(1);
            return new Stack(new Item(sample, stack.id, stack.bundle ? 1 : 64, !stack.bundle, stack.bundle), stack.count);
        }

        @Override
        public BenchStack sampleStack(Stack described) {
            return described.empty() ? BenchStack.EMPTY : (BenchStack) described.item().key();
        }

        @Override
        public List<Stack> describeContents(BenchBundleContents contents) {
            List<Stack> list = new ArrayList<>(contents.items.size());
            for (BenchStack item : contents.items) list.add(describe(item));
            return list;
        }
    };

    private static final class BenchMenuSource implements MenuSource<BenchStack> {
        final List<BenchStack> slots;
        BenchStack carried = BenchStack.EMPTY;

        BenchMenuSource(List<BenchStack> slots) {
            this.slots = slots;
        }

        @Override public boolean valid() { return true; }
        @Override public int containerId() { return 0; }
        @Override public int slotCount() { return slots.size(); }
        @Override public int slotId(int index) { return index; }
        @Override public Region slotRegion(int index) {
            if (index >= 9 && index <= 35) return Region.MAIN;
            if (index >= 36 && index <= 44) return Region.HOTBAR;
            if (index == 45) return Region.OFFHAND;
            return Region.OTHER;
        }
        @Override public int slotPosition(int index) { return index; }
        @Override public int slotLimit(int index) { return 64; }
        @Override public BenchStack slotItem(int index) { return slots.get(index); }
        @Override public BenchStack carriedItem() { return carried; }
    }

    /** Faithful replica of the pre-optimization MinecraftBundlePanelMenu slot cache. */
    private static final class LegacySlotCache {
        private BenchStack[] samples = new BenchStack[0];
        private int[] counts = new int[0];
        private BenchBundleContents[] contents = new BenchBundleContents[0];
        private int[] selected = new int[0];
        private Slot[] builtSlots = new Slot[0];
        private BenchStack cursorSample = BenchStack.EMPTY;
        private int cursorCount;
        private BenchBundleContents cursorContents;
        private int cursorSelected = -1;
        private Stack cachedCursor = Stack.EMPTY;
        private Snapshot cachedSnapshot;

        Snapshot read(BenchMenuSource source) {
            int size = source.slotCount();
            boolean changed = cachedSnapshot == null || samples.length != size;
            if (samples.length != size) {
                samples = new BenchStack[size];
                Arrays.fill(samples, BenchStack.EMPTY);
                counts = new int[size];
                contents = new BenchBundleContents[size];
                selected = new int[size];
                Arrays.fill(selected, -1);
                builtSlots = new Slot[size];
            }
            for (int i = 0; i < size; i++) {
                BenchStack item = source.slotItem(i);
                BenchBundleContents bc = item.isEmpty() ? null : item.bundleContents();
                int sel = bc == null ? -1 : bc.selected;
                boolean match = builtSlots[i] != null && (item.isEmpty()
                        ? counts[i] == 0
                        : counts[i] == item.count && contents[i] == bc && selected[i] == sel
                                && BenchStack.isSameItemSameComponents(item, samples[i]));
                if (!match) {
                    Stack described = STACK_ADAPTER.describe(item);
                    List<Stack> entries = bc == null ? List.of() : STACK_ADAPTER.describeContents(bc);
                    builtSlots[i] = new Slot(source.slotId(i), source.slotRegion(i), source.slotPosition(i),
                            described, entries, source.slotLimit(i), sel);
                    samples[i] = described.empty() ? BenchStack.EMPTY : (BenchStack) described.item().key();
                    counts[i] = item.isEmpty() ? 0 : item.count;
                    contents[i] = bc;
                    selected[i] = sel;
                    changed = true;
                }
            }
            BenchStack carried = source.carriedItem();
            BenchBundleContents cbc = carried.isEmpty() ? null : carried.bundleContents();
            int csel = cbc == null ? -1 : cbc.selected;
            boolean cursorMatch = carried.isEmpty()
                    ? cursorCount == 0
                    : cursorCount == carried.count && cursorContents == cbc && cursorSelected == csel
                            && BenchStack.isSameItemSameComponents(carried, cursorSample);
            if (!cursorMatch) {
                cachedCursor = STACK_ADAPTER.describe(carried);
                cursorSample = cachedCursor.empty() ? BenchStack.EMPTY : (BenchStack) cachedCursor.item().key();
                cursorCount = carried.isEmpty() ? 0 : carried.count;
                cursorContents = cbc;
                cursorSelected = csel;
                changed = true;
            }
            if (!changed) return cachedSnapshot;
            cachedSnapshot = new Snapshot(0, 0, true, cachedCursor, List.of(builtSlots));
            return cachedSnapshot;
        }
    }

    @Test
    void perFrameUpdateWithCarriedBundlesAndActiveEffectsAchievesAtLeastTenPercentSpeedup() {
        runPairedBenchmark(true, true, "carried-bundles + recipe-book + active-effects");
    }

    @Test
    void perFrameUpdateWithNoBundlesCarriedAndActiveEffectsAchievesAtLeastTenPercentSpeedup() {
        runPairedBenchmark(false, false, "no-bundles + active-effects");
    }

    private static void runPairedBenchmark(boolean carryBundles, boolean recipeBookOpen, String label) {
        final int framesPerSample = 4_000;
        final int warmupRounds = 4;
        final int measuredSamples = 11;

        LongSupplier runLegacy = () -> {
            boolean[] keys = new boolean[GLFW.GLFW_KEY_LAST + 1];
            BenchMenuSource source = new BenchMenuSource(createInventorySlots(carryBundles));
            LegacySlotCache legacyMenu = new LegacySlotCache();
            BundlePanelSession session = new BundlePanelSession(new MenuAdapter() {
                @Override public Snapshot read() { return legacyMenu.read(source); }
                @Override public void select(int slot, int index) {}
                @Override public void click(int slot, int button) {}
                @Override public int capacity(int slot, Item item) { return 0; }
            }, View.MERGED, true);
            Map<String, BenchEffect> effects = createActiveEffects();
            long checksum = 0L;

            for (int frame = 0; frame < framesPerSample; frame++) {
                advanceFrame(effects, source, keys, null, frame, carryBundles);

                boolean held = scanKeyboard(keys);
                session.inputHeld(held);
                State state = session.state();
                boolean available = session.busy() || !state.bags().isEmpty();

                int base = recipeBookOpen
                        ? 177 + (SCREEN_WIDTH - IMAGE_WIDTH - 200) / 2
                        : (SCREEN_WIDTH - IMAGE_WIDTH) / 2;
                int baseEffects = legacyEffectsWidth(effects, 20.0f, SCREEN_WIDTH, base, IMAGE_WIDTH);
                int left = session.inventoryLeft(new LayoutInput(
                        SCREEN_WIDTH, SCREEN_HEIGHT, base, TOP_POS, IMAGE_WIDTH, recipeBookOpen, baseEffects),
                        available && state.expanded());
                int leftEffects = left == base ? baseEffects
                        : legacyEffectsWidth(effects, 20.0f, SCREEN_WIDTH, left, IMAGE_WIDTH);
                Layout layout = session.layout(new LayoutInput(
                        SCREEN_WIDTH, SCREEN_HEIGHT, left, TOP_POS, IMAGE_WIDTH, recipeBookOpen, leftEffects));

                checksum = checksum * 31L + state.entries().size()
                        + (available ? layout.x() * 7L + layout.placement().ordinal() : 0L)
                        + left + (held ? 1 : 0);
            }
            return checksum;
        };

        LongSupplier runOptimized = () -> {
            BundlePanelInputTracker tracker = new BundlePanelInputTracker();
            BenchMenuSource source = new BenchMenuSource(createInventorySlots(carryBundles));
            BundlePanelSlotCache<BenchStack, BenchBundleContents> fastMenu = new BundlePanelSlotCache<>(STACK_ADAPTER);
            BundlePanelSession session = new BundlePanelSession(new MenuAdapter() {
                @Override public Snapshot read() { return fastMenu.read(source); }
                @Override public void select(int slot, int index) {}
                @Override public void click(int slot, int button) {}
                @Override public int capacity(int slot, Item item) { return 0; }
            }, View.MERGED, true);
            BundlePanelEffectsCache<String, BenchEffect> effectsCache = new BundlePanelEffectsCache<>(EFFECT_ADAPTER);
            Map<String, BenchEffect> effects = createActiveEffects();
            long checksum = 0L;

            for (int frame = 0; frame < framesPerSample; frame++) {
                long tick = frame / 4L;
                advanceFrame(effects, source, null, tracker, frame, carryBundles);

                boolean held = tracker.anyHeld();
                session.inputHeld(held);
                State state = session.state();
                boolean available = session.busy() || !state.bags().isEmpty();

                int base = recipeBookOpen
                        ? 177 + (SCREEN_WIDTH - IMAGE_WIDTH - 200) / 2
                        : (SCREEN_WIDTH - IMAGE_WIDTH) / 2;
                int left = base;
                Layout layout = null;
                if (available) {
                    if (state.expanded() && !recipeBookOpen) {
                        boolean hasBaseEffects = BundlePanelEffectsCache.hasVisibleEffects(
                                SCREEN_WIDTH, base, IMAGE_WIDTH, effects);
                        left = session.inventoryLeft(SCREEN_WIDTH, base, IMAGE_WIDTH, false, hasBaseEffects, true);
                    }
                    int leftEffects = (!state.expanded() || session.fitsLeft(SCREEN_WIDTH, left, recipeBookOpen))
                            ? 0
                            : effectsCache.effectsWidth(
                                    LEVEL, PLAYER, tick, FONT, LANGUAGE, 20.0f, effects,
                                    SCREEN_WIDTH, left, IMAGE_WIDTH);
                    layout = session.layout(SCREEN_WIDTH, SCREEN_HEIGHT, left, TOP_POS, IMAGE_WIDTH, recipeBookOpen, leftEffects);
                }

                checksum = checksum * 31L + state.entries().size()
                        + (available ? layout.x() * 7L + layout.placement().ordinal() : 0L)
                        + left + (held ? 1 : 0);
            }
            return checksum;
        };

        for (int i = 0; i < warmupRounds; i++) {
            assertEquals(runLegacy.getAsLong(), runOptimized.getAsLong(), "Checksum mismatch during warmup for " + label);
        }

        long[] legacyNanos = new long[measuredSamples];
        long[] optimizedNanos = new long[measuredSamples];
        long legacyChecksum = 0L;
        long optimizedChecksum = 0L;

        for (int i = 0; i < measuredSamples; i++) {
            if ((i & 1) == 0) {
                long start = System.nanoTime();
                legacyChecksum ^= runLegacy.getAsLong();
                legacyNanos[i] = System.nanoTime() - start;

                start = System.nanoTime();
                optimizedChecksum ^= runOptimized.getAsLong();
                optimizedNanos[i] = System.nanoTime() - start;
            } else {
                long start = System.nanoTime();
                optimizedChecksum ^= runOptimized.getAsLong();
                optimizedNanos[i] = System.nanoTime() - start;

                start = System.nanoTime();
                legacyChecksum ^= runLegacy.getAsLong();
                legacyNanos[i] = System.nanoTime() - start;
            }
        }

        assertEquals(legacyChecksum, optimizedChecksum, "Checksum mismatch for " + label);
        Arrays.sort(legacyNanos);
        Arrays.sort(optimizedNanos);
        long legacyMedian = legacyNanos[measuredSamples / 2];
        long optimizedMedian = optimizedNanos[measuredSamples / 2];
        double speedupPct = (1.0 - (double) optimizedMedian / legacyMedian) * 100.0;

        System.out.printf(
                Locale.ROOT,
                "[BundlePanelPerf:%s] legacyMedian=%dns optimizedMedian=%dns speedup=%.1f%%%n",
                label, legacyMedian, optimizedMedian, speedupPct);

        assertTrue(
                optimizedMedian * 10L <= legacyMedian * 9L,
                () -> "Expected >= 10% speedup for " + label
                        + ", got legacyMedian=" + legacyMedian + "ns vs optimizedMedian=" + optimizedMedian + "ns");
    }

    // Model the old GLFW key range in memory, excluding JNI overhead from the baseline.
    private static boolean scanKeyboard(boolean[] keys) {
        for (int key = GLFW.GLFW_KEY_SPACE; key <= GLFW.GLFW_KEY_LAST; key++) {
            if (keys[key]) return true;
        }
        return false;
    }

    private static int legacyEffectsWidth(
            Map<String, BenchEffect> activeEffects, float tickrate, int screenWidth, int left, int imageWidth) {
        int available = screenWidth - left - imageWidth - 2;
        if (available < 32) return 0;
        int maxWidth = available >= 120 ? available - 7 : 32;
        int result = 0;
        for (BenchEffect effect : activeEffects.values()) {
            int nameW = EFFECT_ADAPTER.measureNameWidth(effect);
            int durW = EFFECT_ADAPTER.measureDurationWidth(effect, tickrate);
            result = Math.max(result, Math.min(maxWidth, 39 + Math.max(nameW, durW)) + 7);
        }
        return result;
    }

    private static void advanceFrame(
            Map<String, BenchEffect> effects,
            BenchMenuSource source,
            boolean[] keys,
            BundlePanelInputTracker tracker,
            int frame,
            boolean carryBundles) {
        if (frame > 0 && (frame & 3) == 0) {
            for (BenchEffect effect : effects.values()) {
                if (effect.duration > 1) effect.duration--;
            }
        }
        if (frame == 500 || frame == 1500) {
            if (keys != null) keys[GLFW.GLFW_KEY_LEFT_SHIFT] = true;
            if (tracker != null) tracker.onKeyPress(GLFW.GLFW_KEY_LEFT_SHIFT);
        } else if (frame == 540 || frame == 1540) {
            if (keys != null) keys[GLFW.GLFW_KEY_LEFT_SHIFT] = false;
            if (tracker != null) tracker.onKeyRelease(GLFW.GLFW_KEY_LEFT_SHIFT);
        }
        if (frame > 0 && frame % 800 == 0) {
            BenchStack stack = source.slots.get(10);
            stack.count = stack.count == 64 ? 63 : 64;
            if (carryBundles) {
                BenchStack bag = source.slots.get(36);
                bag.setComponent("bundle_contents", new BenchBundleContents(
                        List.of(new BenchStack("stone", 20 + (frame / 800), false),
                                new BenchStack("oak_planks", 16, false)),
                        -1));
            }
        }
    }

    private static List<BenchStack> createInventorySlots(boolean carryBundles) {
        List<BenchStack> slots = new ArrayList<>(INVENTORY_SLOTS);
        for (int i = 0; i < INVENTORY_SLOTS; i++) {
            if (i < 5) {
                slots.add(BenchStack.EMPTY);
            } else if (carryBundles && (i == 36 || i == 37 || i == 9)) {
                BenchStack bag = new BenchStack("bundle", 1, true);
                bag.setComponent("custom_name", "Travel Bag " + i);
                bag.setComponent("bundle_contents", new BenchBundleContents(
                        List.of(new BenchStack("stone", 20, false),
                                new BenchStack("oak_planks", 16, false),
                                new BenchStack("torch", 12, false)),
                        -1));
                slots.add(bag);
            } else if (i % 5 == 0) {
                BenchStack tool = new BenchStack("netherite_pickaxe_" + i, 1, false);
                tool.setComponent("damage", i * 3);
                tool.setComponent("enchantments", Map.of("efficiency", 5, "unbreaking", 3, "mending", 1));
                tool.setComponent("custom_name", "Miner " + i);
                slots.add(tool);
            } else {
                BenchStack block = new BenchStack("block_" + (i % 12), 64, false);
                block.setComponent("lore", List.of("Slot " + i));
                slots.add(block);
            }
        }
        return slots;
    }

    private static Map<String, BenchEffect> createActiveEffects() {
        Map<String, BenchEffect> effects = new LinkedHashMap<>();
        effects.put("speed", new BenchEffect("Speed", 1, 3600, false));
        effects.put("haste", new BenchEffect("Haste", 1, 340, false));
        effects.put("strength", new BenchEffect("Strength", 1, 3600, false));
        effects.put("regeneration", new BenchEffect("Regeneration", 0, 900, false));
        effects.put("resistance", new BenchEffect("Resistance", 2, 3600, false));
        effects.put("hero_of_the_village", new BenchEffect("Hero of the Village", 4, 24000, false));
        return effects;
    }

    private static String romanLevel(int level) {
        return switch (level) {
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> Integer.toString(level);
        };
    }

    private static int measureTextWidth(String text) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            width += (c == ' ' || c == 'i' || c == 'l' || c == ':') ? 4 : 6;
        }
        return width;
    }
}
