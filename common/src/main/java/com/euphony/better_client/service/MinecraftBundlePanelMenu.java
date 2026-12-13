package com.euphony.better_client.service;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundSelectBundleItemPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

import java.util.ArrayList;
import java.util.List;

import static com.euphony.better_client.service.BundlePanelSession.*;

/** Only this adapter knows menu slots, component snapshots, and vanilla packets. */
public final class MinecraftBundlePanelMenu implements MenuAdapter {
    private final Minecraft minecraft = Minecraft.getInstance();
    private final InventoryScreen screen;
    private SlotCache[] slotCaches = new SlotCache[0];
    private ItemStack cachedCursorSample = ItemStack.EMPTY;
    private int cachedCursorCount;
    private BundleContents cachedCursorContents;
    private int cachedCursorSelected = -1;
    private Stack cachedCursorStack = Stack.EMPTY;
    private Snapshot cachedSnapshot;
    private boolean cachedValid;
    private int cachedContainerId = -1;

    public MinecraftBundlePanelMenu(InventoryScreen screen) { this.screen = screen; }

    private boolean isValid() {
        return minecraft.player != null && minecraft.screen == screen
                && minecraft.player.containerMenu == screen.getMenu() && minecraft.getConnection() != null;
    }

    @Override
    public Snapshot read() {
        boolean valid = isValid();
        int containerId = screen.getMenu().containerId;
        var menuSlots = screen.getMenu().slots;
        int size = menuSlots.size();
        boolean changed = cachedSnapshot == null || cachedValid != valid || cachedContainerId != containerId
                || slotCaches.length != size;
        if (slotCaches.length != size) {
            slotCaches = new SlotCache[size];
            for (int i = 0; i < size; i++) slotCaches[i] = new SlotCache();
        }
        var playerInventory = minecraft.player == null ? null : minecraft.player.getInventory();
        for (int i = 0; i < size; i++) {
            net.minecraft.world.inventory.Slot menuSlot = menuSlots.get(i);
            int position = menuSlot.getContainerSlot();
            Region region = Region.OTHER;
            if (playerInventory != null && menuSlot.container == playerInventory) {
                if (position >= 9 && position <= 35) region = Region.MAIN;
                else if (position >= 0 && position <= 8) region = Region.HOTBAR;
                else if (position == 40) region = Region.OFFHAND;
            }
            ItemStack item = menuSlot.getItem();
            int limit = menuSlot.getMaxStackSize();
            BundleContents contents = item.isEmpty() ? null : item.get(DataComponents.BUNDLE_CONTENTS);
            int selected = contents == null ? -1 : contents.getSelectedItemIndex();
            SlotCache cache = slotCaches[i];
            if (!cache.matches(menuSlot.index, region, position, limit, item, contents, selected)) {
                List<Stack> entries = contents == null ? List.of()
                        : contents.itemCopyStream().map(MinecraftBundlePanelMenu::describeOwned).toList();
                Slot built = new Slot(menuSlot.index, region, position, describe(item), entries, limit, selected);
                cache.update(menuSlot.index, region, position, limit, item, contents, selected, built);
                changed = true;
            }
        }
        ItemStack carried = screen.getMenu().getCarried();
        BundleContents cursorContents = carried.isEmpty() ? null : carried.get(DataComponents.BUNDLE_CONTENTS);
        int cursorSelected = cursorContents == null ? -1 : cursorContents.getSelectedItemIndex();
        boolean cursorMatches = carried.isEmpty()
                ? cachedCursorCount == 0
                : cachedCursorCount == carried.getCount()
                        && cachedCursorContents == cursorContents
                        && cachedCursorSelected == cursorSelected
                        && ItemStack.isSameItemSameComponents(carried, cachedCursorSample);
        if (!cursorMatches) {
            cachedCursorStack = describe(carried);
            cachedCursorSample = carried.isEmpty() ? ItemStack.EMPTY : ((StackKey) cachedCursorStack.item().key()).sample();
            cachedCursorCount = carried.isEmpty() ? 0 : carried.getCount();
            cachedCursorContents = cursorContents;
            cachedCursorSelected = cursorSelected;
            changed = true;
        }
        if (!changed) return cachedSnapshot;
        List<Slot> slots = new ArrayList<>(size);
        for (int i = 0; i < size; i++) slots.add(slotCaches[i].slot);
        cachedValid = valid;
        cachedContainerId = containerId;
        // State IDs acknowledge predictions, so they must not invalidate an otherwise equal snapshot.
        cachedSnapshot = new Snapshot(containerId, 0, valid, cachedCursorStack, slots);
        return cachedSnapshot;
    }

    @Override
    public void select(int id, int index) {
        ItemStack bag = screen.getMenu().getSlot(id).getItem();
        BundleContents contents = bag.get(DataComponents.BUNDLE_CONTENTS);
        if (contents == null || index < 0 || index >= contents.size() || minecraft.getConnection() == null) return;
        // Selection is a toggle and is not serialized in BundleContents. Clear both ends first,
        // including when the locally selected index already looks right after a server update.
        BundleItem.toggleSelectedItem(bag, -1);
        minecraft.getConnection().send(new ServerboundSelectBundleItemPacket(id, -1));
        BundleItem.toggleSelectedItem(bag, index);
        minecraft.getConnection().send(new ServerboundSelectBundleItemPacket(id, index));
    }

    @Override
    public void click(int id, int button) {
        if (!isValid()) return;
        net.minecraft.world.inventory.Slot slot = screen.getMenu().getSlot(id);
        // A transfer is many clicks; vanilla would play a bundle sound per item and exhaust the
        // sound pool, so the panel's own clicks stay silent.
        QuietClicks.run(() -> ((AbstractContainerScreen<?>) screen).slotClicked(slot, id, button, ContainerInput.PICKUP));
    }

    @Override
    public int capacity(int id, Item item) {
        BundleContents contents = screen.getMenu().getSlot(id).getItem().get(DataComponents.BUNDLE_CONTENTS);
        if (contents == null || contents.weight().isError()) return 0;
        ItemStack candidate = displayStack(item).copyWithCount(item.maxStack());
        return new BundleContents.Mutable(contents).tryInsert(candidate);
    }

    /** Returns a read-only count-1 sample stack for rendering and tooltips without per-frame copies. */
    public static ItemStack displayStack(Item item) { return ((StackKey) item.key()).sample(); }
    public static ItemStack sample(Item item) { return displayStack(item).copy(); }

    private static Stack describe(ItemStack item) {
        if (item.isEmpty()) return Stack.EMPTY;
        int count = item.getCount();
        return describeSingle(item.copyWithCount(1), count);
    }

    private static Stack describeOwned(ItemStack copy) {
        if (copy.isEmpty()) return Stack.EMPTY;
        int count = copy.getCount();
        copy.setCount(1);
        return describeSingle(copy, count);
    }

    private static Stack describeSingle(ItemStack single, int count) {
        boolean bundle = single.is(ItemTags.BUNDLES) && single.has(DataComponents.BUNDLE_CONTENTS);
        return new Stack(new Item(new StackKey(single), single.getHoverName().getString(),
                single.getMaxStackSize(), single.isStackable(), bundle), count);
    }

    private static final class SlotCache {
        int id;
        Region region;
        int position;
        int limit;
        ItemStack sample = ItemStack.EMPTY;
        int count;
        BundleContents contents;
        int selected = -1;
        Slot slot;

        boolean matches(int id, Region region, int position, int limit, ItemStack item, BundleContents contents, int selected) {
            if (slot == null || this.id != id || this.region != region || this.position != position || this.limit != limit) {
                return false;
            }
            if (item.isEmpty()) return count == 0;
            return count == item.getCount()
                    && this.contents == contents
                    && this.selected == selected
                    && ItemStack.isSameItemSameComponents(item, sample);
        }

        void update(int id, Region region, int position, int limit, ItemStack item, BundleContents contents, int selected, Slot slot) {
            this.id = id;
            this.region = region;
            this.position = position;
            this.limit = limit;
            this.sample = item.isEmpty() ? ItemStack.EMPTY : ((StackKey) slot.stack().item().key()).sample();
            this.count = item.isEmpty() ? 0 : item.getCount();
            this.contents = contents;
            this.selected = selected;
            this.slot = slot;
        }
    }

    private static final class StackKey {
        private final ItemStack sample;
        private final int hash;
        private String sortKey;

        StackKey(ItemStack sample) {
            this.sample = sample;
            this.hash = ItemStack.hashItemAndComponents(sample);
        }

        ItemStack sample() { return sample; }

        @Override
        public boolean equals(Object other) {
            return this == other || other instanceof StackKey key
                    && hash == key.hash
                    && ItemStack.isSameItemSameComponents(sample, key.sample);
        }

        @Override
        public int hashCode() { return hash; }

        @Override
        public String toString() {
            if (sortKey == null) {
                sortKey = BuiltInRegistries.ITEM.getKey(sample.getItem()) + ":" + sample.getComponents();
            }
            return sortKey;
        }
    }
}
