package com.euphony.better_client.utils.mc;

import com.euphony.better_client.mixin.accessor.AbstractContainerScreenInvoker;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

public final class ScreenUtils {
    private ScreenUtils() {
    }

    public static @Nullable SlotWidget getHoveredSlot(AbstractContainerScreen<?> screen) {
        return ((AbstractContainerScreenInvoker) screen).better_client$getHoveredSlot();
    }

    public static @Nullable SlotWidget findSlotWidget(AbstractContainerScreen<?> screen, Slot slot) {
        if (screen == null || slot == null) {
            return null;
        }
        for (var child : screen.children()) {
            if (child instanceof SlotGroup group) {
                for (SlotWidget widget : group.children()) {
                    if (widget.slot() == slot) {
                        return widget;
                    }
                }
            }
        }
        return null;
    }

    public static void clickSlot(
            AbstractContainerScreen<?> screen, int slotIndex, int buttonNum, ContainerInput containerInput) {
        Slot slot = screen.getMenu().getSlot(slotIndex);
        clickSlot(screen, findSlotWidget(screen, slot), slotIndex, buttonNum, containerInput);
    }

    public static void clickSlot(
            AbstractContainerScreen<?> screen,
            @Nullable SlotWidget slotWidget,
            int slotIndex,
            int buttonNum,
            ContainerInput containerInput) {
        ((AbstractContainerScreenInvoker) screen).better_client$slotClicked(slotWidget, slotIndex, buttonNum, containerInput);
    }
}
