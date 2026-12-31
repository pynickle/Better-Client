package com.euphony.better_client.service;

import com.euphony.better_client.mixin.accessor.PatchedDataComponentMapAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundSelectBundleItemPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

import java.util.List;

import static com.euphony.better_client.service.BundlePanelSession.*;

/** Only this adapter knows menu slots, component snapshots, and vanilla packets. */
public final class MinecraftBundlePanelMenu implements MenuAdapter {
    private static final BundlePanelSlotCache.StackAdapter<ItemStack, BundleContents> STACK_ADAPTER =
            new BundlePanelSlotCache.StackAdapter<>() {
                @Override
                public boolean isEmpty(ItemStack stack) {
                    return stack.isEmpty();
                }

                @Override
                public int count(ItemStack stack) {
                    return stack.getCount();
                }

                @Override
                public Object captureComponentToken(ItemStack stack) {
                    return stack.getComponents() instanceof PatchedDataComponentMapAccessor accessor
                            ? capturePatchToken(accessor) : null;
                }

                @Override
                public boolean matchesComponentToken(ItemStack stack, Object token) {
                    return stack.getComponents() instanceof PatchedDataComponentMapAccessor accessor
                            && matchesPatchToken(accessor, token);
                }

                @Override
                public BundleContents bundleContents(ItemStack stack) {
                    return stack.get(DataComponents.BUNDLE_CONTENTS);
                }

                @Override
                public int selectedIndex(BundleContents contents) {
                    return contents == null ? -1 : contents.getSelectedItemIndex();
                }

                @Override
                public boolean isSameItemSameComponents(ItemStack a, ItemStack b) {
                    return ItemStack.isSameItemSameComponents(a, b);
                }

                @Override
                public Stack describe(ItemStack stack) {
                    return MinecraftBundlePanelMenu.describe(stack);
                }

                @Override
                public ItemStack sampleStack(Stack described) {
                    return described.empty() ? ItemStack.EMPTY : displayStack(described.item());
                }

                @Override
                public List<Stack> describeContents(BundleContents contents) {
                    return contents.itemCopyStream().map(MinecraftBundlePanelMenu::describeOwned).toList();
                }
            };

    private final Minecraft minecraft = Minecraft.getInstance();
    private final InventoryScreen screen;
    private final BundlePanelSlotCache<ItemStack, BundleContents> snapshotCache =
            new BundlePanelSlotCache<>(STACK_ADAPTER);
    private final LiveMenuSource menuSource = new LiveMenuSource();

    public MinecraftBundlePanelMenu(InventoryScreen screen) { this.screen = screen; }

    private boolean isValid() {
        return minecraft.player != null && minecraft.screen == screen
                && minecraft.player.containerMenu == screen.getMenu() && minecraft.getConnection() != null;
    }

    @Override
    public Snapshot read() {
        menuSource.refresh(
                isValid(),
                screen.getMenu().containerId,
                screen.getMenu().slots,
                minecraft.player == null ? null : minecraft.player.getInventory(),
                screen.getMenu().getCarried());
        try {
            return snapshotCache.read(menuSource);
        } finally {
            menuSource.clear();
        }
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

    /**
     * Arms copy-on-write on {@code accessor} and returns its current patch map identity.
     * Any in-place component mutation calls {@code ensureMapOwnership()}, allocating a new patch map
     * and clearing {@code copyOnWrite}, so {@link #matchesPatchToken} immediately fails.
     */
    static Object capturePatchToken(PatchedDataComponentMapAccessor accessor) {
        if (!accessor.better_client$copyOnWrite()) {
            accessor.better_client$setCopyOnWrite(true);
        }
        return accessor.better_client$patch();
    }

    static boolean matchesPatchToken(PatchedDataComponentMapAccessor accessor, Object token) {
        return token != null && accessor.better_client$copyOnWrite() && accessor.better_client$patch() == token;
    }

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

    private static final class LiveMenuSource implements BundlePanelSlotCache.MenuSource<ItemStack> {
        private boolean valid;
        private int containerId;
        private List<net.minecraft.world.inventory.Slot> slots = List.of();
        private Inventory playerInventory;
        private ItemStack carried = ItemStack.EMPTY;

        void refresh(
                boolean valid,
                int containerId,
                List<net.minecraft.world.inventory.Slot> slots,
                Inventory playerInventory,
                ItemStack carried) {
            this.valid = valid;
            this.containerId = containerId;
            this.slots = slots;
            this.playerInventory = playerInventory;
            this.carried = carried;
        }

        void clear() {
            this.slots = List.of();
            this.playerInventory = null;
            this.carried = ItemStack.EMPTY;
        }

        @Override
        public boolean valid() { return valid; }

        @Override
        public int containerId() { return containerId; }

        @Override
        public int slotCount() { return slots.size(); }

        @Override
        public int slotId(int index) { return slots.get(index).index; }

        @Override
        public Region slotRegion(int index) {
            net.minecraft.world.inventory.Slot menuSlot = slots.get(index);
            if (playerInventory != null && menuSlot.container == playerInventory) {
                int position = menuSlot.getContainerSlot();
                if (position >= 9 && position <= 35) return Region.MAIN;
                if (position >= 0 && position <= 8) return Region.HOTBAR;
                if (position == 40) return Region.OFFHAND;
            }
            return Region.OTHER;
        }

        @Override
        public int slotPosition(int index) { return slots.get(index).getContainerSlot(); }

        @Override
        public int slotLimit(int index) { return slots.get(index).getMaxStackSize(); }

        @Override
        public ItemStack slotItem(int index) { return slots.get(index).getItem(); }

        @Override
        public ItemStack carriedItem() { return carried; }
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
