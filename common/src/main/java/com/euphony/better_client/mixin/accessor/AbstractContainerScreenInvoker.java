package com.euphony.better_client.mixin.accessor;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenInvoker {
    @Invoker("getHoveredSlot")
    @Nullable SlotWidget better_client$getHoveredSlot();

    @Invoker("slotClicked")
    void better_client$slotClicked(
            @Nullable SlotWidget slotWidget, int slotId, int buttonNum, ContainerInput containerInput);
}
