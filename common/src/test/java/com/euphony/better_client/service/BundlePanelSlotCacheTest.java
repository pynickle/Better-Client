package com.euphony.better_client.service;

import com.euphony.better_client.mixin.accessor.PatchedDataComponentMapAccessor;
import com.euphony.better_client.service.BundlePanelSlotCache.MenuSource;
import com.euphony.better_client.service.BundlePanelSlotCache.StackAdapter;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.euphony.better_client.service.BundlePanelSession.*;
import static org.junit.jupiter.api.Assertions.*;

class BundlePanelSlotCacheTest {
    private static final class FakeBundleContents {
        final List<FakeStack> items;
        final int selected;

        FakeBundleContents(List<FakeStack> items, int selected) {
            this.items = List.copyOf(items);
            this.selected = selected;
        }

        @Override
        public boolean equals(Object other) {
            // Mirrors vanilla BundleContents.equals: compares item list, ignores selected index.
            return this == other || other instanceof FakeBundleContents c && items.equals(c.items);
        }

        @Override
        public int hashCode() {
            return items.hashCode();
        }
    }

    private static final class FakeStack {
        static final FakeStack EMPTY = new FakeStack("", 0, false);

        final String itemId;
        int count;
        final boolean bundle;
        Map<String, Object> patch;
        boolean copyOnWrite;

        FakeStack(String itemId, int count, boolean bundle) {
            this(itemId, count, bundle, new LinkedHashMap<>(), true);
        }

        private FakeStack(String itemId, int count, boolean bundle, Map<String, Object> patch, boolean copyOnWrite) {
            this.itemId = itemId;
            this.count = count;
            this.bundle = bundle;
            this.patch = patch;
            this.copyOnWrite = copyOnWrite;
        }

        boolean isEmpty() {
            return this == EMPTY || count <= 0 || itemId.isEmpty();
        }

        void setComponent(String key, Object value) {
            ensureOwnership();
            if (value == null) patch.remove(key);
            else patch.put(key, value);
        }

        void setBundleContents(FakeBundleContents contents) {
            setComponent("bundle_contents", contents);
        }

        FakeBundleContents bundleContents() {
            return (FakeBundleContents) patch.get("bundle_contents");
        }

        FakeStack copyWithCount(int newCount) {
            if (isEmpty()) return EMPTY;
            this.copyOnWrite = true;
            return new FakeStack(itemId, newCount, bundle, this.patch, true);
        }

        private void ensureOwnership() {
            if (copyOnWrite) {
                patch = new LinkedHashMap<>(patch);
                copyOnWrite = false;
            }
        }

        @Override
        public boolean equals(Object other) {
            return this == other || other instanceof FakeStack s
                    && count == s.count && itemId.equals(s.itemId) && patch.equals(s.patch);
        }

        @Override
        public int hashCode() {
            return Objects.hash(itemId, count, patch);
        }
    }

    private static final class CountingAdapter implements StackAdapter<FakeStack, FakeBundleContents> {
        int deepEqualCalls;
        int bundleContentsCalls;
        int describeCalls;

        @Override
        public boolean isEmpty(FakeStack stack) {
            return stack == null || stack.isEmpty();
        }

        @Override
        public int count(FakeStack stack) {
            return stack.count;
        }

        @Override
        public Object captureComponentToken(FakeStack stack) {
            stack.copyOnWrite = true;
            return stack.patch;
        }

        @Override
        public boolean matchesComponentToken(FakeStack stack, Object token) {
            return token != null && stack.copyOnWrite && stack.patch == token;
        }

        @Override
        public FakeBundleContents bundleContents(FakeStack stack) {
            bundleContentsCalls++;
            return stack.bundleContents();
        }

        @Override
        public int selectedIndex(FakeBundleContents contents) {
            return contents == null ? -1 : contents.selected;
        }

        @Override
        public boolean isSameItemSameComponents(FakeStack a, FakeStack b) {
            deepEqualCalls++;
            if (a.isEmpty() && b.isEmpty()) return true;
            return a.itemId.equals(b.itemId) && a.patch.equals(b.patch);
        }

        @Override
        public Stack describe(FakeStack stack) {
            describeCalls++;
            if (stack.isEmpty()) return Stack.EMPTY;
            FakeStack sample = stack.copyWithCount(1);
            return new Stack(new Item(sample, stack.itemId, stack.bundle ? 1 : 64, !stack.bundle, stack.bundle), stack.count);
        }

        @Override
        public FakeStack sampleStack(Stack described) {
            return described.empty() ? FakeStack.EMPTY : (FakeStack) described.item().key();
        }

        @Override
        public List<Stack> describeContents(FakeBundleContents contents) {
            List<Stack> list = new ArrayList<>(contents.items.size());
            for (FakeStack s : contents.items) {
                list.add(describe(s));
            }
            return list;
        }
    }

    private static final class FakeMenuSource implements MenuSource<FakeStack> {
        boolean valid = true;
        int containerId = 1;
        final List<FakeStack> items;
        FakeStack carried = FakeStack.EMPTY;

        FakeMenuSource(List<FakeStack> items) {
            this.items = new ArrayList<>(items);
        }

        @Override public boolean valid() { return valid; }
        @Override public int containerId() { return containerId; }
        @Override public int slotCount() { return items.size(); }
        @Override public int slotId(int index) { return index; }
        @Override public Region slotRegion(int index) { return index == 0 ? Region.HOTBAR : Region.MAIN; }
        @Override public int slotPosition(int index) { return index; }
        @Override public int slotLimit(int index) { return 64; }
        @Override public FakeStack slotItem(int index) { return items.get(index); }
        @Override public FakeStack carriedItem() { return carried; }
    }

    @Test
    void unchangedSlotsShortCircuitBeforeDeepComponentEqualityAndBundleLookups() {
        CountingAdapter adapter = new CountingAdapter();
        BundlePanelSlotCache<FakeStack, FakeBundleContents> cache = new BundlePanelSlotCache<>(adapter);
        FakeStack sword = new FakeStack("diamond_sword", 1, false);
        sword.setComponent("damage", 12);
        FakeStack bag = new FakeStack("bundle", 1, true);
        bag.setBundleContents(new FakeBundleContents(List.of(new FakeStack("stone", 16, false)), 0));
        FakeMenuSource menu = new FakeMenuSource(List.of(bag, sword, FakeStack.EMPTY));

        Snapshot first = cache.read(menu);
        assertEquals(3, first.slots().size());
        assertEquals(16, first.slots().getFirst().contents().getFirst().count());

        adapter.deepEqualCalls = 0;
        adapter.bundleContentsCalls = 0;
        adapter.describeCalls = 0;

        for (int frame = 0; frame < 100; frame++) {
            assertSame(first, cache.read(menu));
        }
        assertEquals(0, adapter.deepEqualCalls, "Unchanged slots must not run deep component equality");
        assertEquals(0, adapter.bundleContentsCalls, "Unchanged slots must not query bundle contents");
        assertEquals(0, adapter.describeCalls, "Unchanged slots must not re-describe stacks");
    }

    @Test
    void detectsInPlaceCountComponentAndBundleMutationsImmediately() {
        CountingAdapter adapter = new CountingAdapter();
        BundlePanelSlotCache<FakeStack, FakeBundleContents> cache = new BundlePanelSlotCache<>(adapter);
        FakeStack stone = new FakeStack("stone", 10, false);
        FakeStack sword = new FakeStack("diamond_sword", 1, false);
        sword.setComponent("damage", 5);
        FakeStack bag = new FakeStack("bundle", 1, true);
        bag.setBundleContents(new FakeBundleContents(List.of(new FakeStack("stone", 10, false)), 0));
        FakeMenuSource menu = new FakeMenuSource(List.of(bag, stone, sword));

        Snapshot s0 = cache.read(menu);

        // 1. In-place stack count change (no deep equality needed).
        adapter.deepEqualCalls = 0;
        stone.count = 9;
        Snapshot s1 = cache.read(menu);
        assertNotSame(s0, s1);
        assertEquals(9, s1.slots().get(1).stack().count());
        assertEquals(0, adapter.deepEqualCalls);

        // 2. In-place component mutation on sword (slow path fetches bundleContents only once, not twice).
        adapter.deepEqualCalls = 0;
        adapter.bundleContentsCalls = 0;
        sword.setComponent("damage", 6);
        Snapshot s2 = cache.read(menu);
        assertNotSame(s1, s2);
        assertEquals(1, adapter.deepEqualCalls);
        assertEquals(1, adapter.bundleContentsCalls, "Slow-path mutation must reuse fetched bundleContents");
        // Fast path re-armed for subsequent frames.
        adapter.deepEqualCalls = 0;
        adapter.bundleContentsCalls = 0;
        assertSame(s2, cache.read(menu));
        assertEquals(0, adapter.deepEqualCalls);
        assertEquals(0, adapter.bundleContentsCalls);

        // 3. In-place bundle contents mutation (also fetches bundleContents only once).
        adapter.deepEqualCalls = 0;
        adapter.bundleContentsCalls = 0;
        bag.setBundleContents(new FakeBundleContents(List.of(new FakeStack("stone", 24, false)), 0));
        Snapshot s3 = cache.read(menu);
        assertNotSame(s2, s3);
        assertEquals(1, adapter.bundleContentsCalls, "Mutated bundle slot must not query bundleContents twice");
        assertEquals(24, s3.slots().getFirst().contents().getFirst().count());
        assertSame(s3, cache.read(menu));

        // 4. In-place bundle selected-index change (same items, different selected index).
        bag.setBundleContents(new FakeBundleContents(List.of(new FakeStack("stone", 24, false)), -1));
        Snapshot s4 = cache.read(menu);
        assertNotSame(s3, s4);
        assertEquals(-1, s4.slots().getFirst().selected());
        adapter.deepEqualCalls = 0;
        assertSame(s4, cache.read(menu));
        assertEquals(0, adapter.deepEqualCalls);

        // 5. In-place count shrunk to zero (emptied in-place).
        stone.count = 0;
        Snapshot s5 = cache.read(menu);
        assertNotSame(s4, s5);
        assertTrue(s5.slots().get(1).stack().empty());
        assertSame(s5, cache.read(menu));

        // 6. Cursor in-place component mutation.
        FakeStack cursor = new FakeStack("apple", 4, false);
        menu.carried = cursor;
        Snapshot s6 = cache.read(menu);
        assertEquals(4, s6.cursor().count());
        adapter.deepEqualCalls = 0;
        assertSame(s6, cache.read(menu));
        assertEquals(0, adapter.deepEqualCalls);

        cursor.setComponent("custom_name", "Golden-ish");
        Snapshot s7 = cache.read(menu);
        assertNotSame(s6, s7);
        adapter.deepEqualCalls = 0;
        assertSame(s7, cache.read(menu));
        assertEquals(0, adapter.deepEqualCalls);
    }

    @Test
    void equalReplacementStackAndRevertedMutationPreserveSnapshotAndRearmFastPath() {
        CountingAdapter adapter = new CountingAdapter();
        BundlePanelSlotCache<FakeStack, FakeBundleContents> cache = new BundlePanelSlotCache<>(adapter);
        FakeStack sword = new FakeStack("diamond_sword", 1, false);
        sword.setComponent("damage", 5);
        FakeMenuSource menu = new FakeMenuSource(List.of(sword));

        Snapshot s0 = cache.read(menu);

        // Server sync replaces the slot with an equal new stack instance.
        FakeStack syncedCopy = new FakeStack("diamond_sword", 1, false);
        syncedCopy.setComponent("damage", 5);
        menu.items.set(0, syncedCopy);

        adapter.deepEqualCalls = 0;
        assertSame(s0, cache.read(menu), "Equal replacement must not invalidate snapshot");
        assertEquals(1, adapter.deepEqualCalls);

        // Next frame uses the fast path on the new stack instance.
        adapter.deepEqualCalls = 0;
        assertSame(s0, cache.read(menu));
        assertEquals(0, adapter.deepEqualCalls);

        // In-place edit reverted back to original value before read().
        syncedCopy.setComponent("damage", 99);
        syncedCopy.setComponent("damage", 5);
        adapter.deepEqualCalls = 0;
        assertSame(s0, cache.read(menu));
        assertEquals(1, adapter.deepEqualCalls);

        // Fast path re-armed again.
        adapter.deepEqualCalls = 0;
        assertSame(s0, cache.read(menu));
        assertEquals(0, adapter.deepEqualCalls);
    }

    @Test
    void realPatchedDataComponentMapTokenInvalidatesOnEveryInPlaceMutationIncludingCopyAfterEdit() throws Exception {
        DataComponentType<String> nameType = dummyComponentType();
        DataComponentType<Integer> damageType = dummyComponentType();

        PatchedDataComponentMap map = new PatchedDataComponentMap(DataComponentMap.EMPTY);
        PatchedDataComponentMapAccessor accessor = reflectiveAccessor(map);
        Object token0 = MinecraftBundlePanelMenu.capturePatchToken(accessor);
        assertTrue(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token0));

        // 1. set() from empty patch invalidates immediately.
        map.set(nameType, "alpha");
        assertFalse(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token0));

        // Re-arm on non-empty patch.
        Object token1 = MinecraftBundlePanelMenu.capturePatchToken(accessor);
        assertTrue(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token1));

        // 2. set() followed by copy() before next check STILL invalidates token1 (patch reference changed!).
        map.set(damageType, 7);
        PatchedDataComponentMap copy = map.copy();
        assertNotNull(copy);
        assertFalse(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token1),
                "External copy() after mutation must not mask a changed patch map");

        // 3. remove() invalidates.
        Object token2 = MinecraftBundlePanelMenu.capturePatchToken(accessor);
        assertTrue(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token2));
        map.remove(damageType);
        assertFalse(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token2));

        // 4. applyPatch() invalidates.
        Object token3 = MinecraftBundlePanelMenu.capturePatchToken(accessor);
        assertTrue(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token3));
        map.applyPatch(DataComponentPatch.builder().set(damageType, 12).build());
        assertFalse(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token3));

        // 5. restorePatch() invalidates.
        Object token4 = MinecraftBundlePanelMenu.capturePatchToken(accessor);
        assertTrue(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token4));
        map.restorePatch(DataComponentPatch.EMPTY);
        assertFalse(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token4));

        // 6. clearPatch() invalidates even on an already-empty mutable patch map.
        Object token5 = MinecraftBundlePanelMenu.capturePatchToken(accessor);
        assertTrue(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token5));
        map.clearPatch();
        assertFalse(MinecraftBundlePanelMenu.matchesPatchToken(accessor, token5));
    }

    private static PatchedDataComponentMapAccessor reflectiveAccessor(PatchedDataComponentMap map) throws Exception {
        Field patchField = PatchedDataComponentMap.class.getDeclaredField("patch");
        Field cowField = PatchedDataComponentMap.class.getDeclaredField("copyOnWrite");
        patchField.setAccessible(true);
        cowField.setAccessible(true);
        return new PatchedDataComponentMapAccessor() {
            @Override
            @SuppressWarnings("unchecked")
            public Reference2ObjectMap<DataComponentType<?>, Optional<?>> better_client$patch() {
                try {
                    return (Reference2ObjectMap<DataComponentType<?>, Optional<?>>) patchField.get(map);
                } catch (IllegalAccessException e) {
                    throw new AssertionError(e);
                }
            }

            @Override
            public boolean better_client$copyOnWrite() {
                try {
                    return cowField.getBoolean(map);
                } catch (IllegalAccessException e) {
                    throw new AssertionError(e);
                }
            }

            @Override
            public void better_client$setCopyOnWrite(boolean value) {
                try {
                    cowField.setBoolean(map, value);
                } catch (IllegalAccessException e) {
                    throw new AssertionError(e);
                }
            }
        };
    }

    private static <T> DataComponentType<T> dummyComponentType() {
        return new DataComponentType<>() {
            @Override public Codec<T> codec() { return null; }
            @Override public boolean ignoreSwapAnimation() { return false; }
            @Override public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() { return null; }
        };
    }
}
