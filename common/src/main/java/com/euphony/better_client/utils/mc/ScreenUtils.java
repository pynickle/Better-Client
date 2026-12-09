package com.euphony.better_client.utils.mc;

import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

public final class ScreenUtils {
    private ScreenUtils() {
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
}
