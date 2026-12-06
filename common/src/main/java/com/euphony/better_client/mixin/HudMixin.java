package com.euphony.better_client.mixin;

import com.euphony.better_client.service.NewItemMarker;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class HudMixin {
    @Inject(
            method = "renderSlot",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",
                    shift = Shift.AFTER))
    private void better_client$renderHotbarNewItemMarker(
            GuiGraphics graphics,
            int x,
            int y,
            DeltaTracker deltaTracker,
            Player player,
            ItemStack itemStack,
            int seed,
            CallbackInfo ci) {
        Inventory inventory = player.getInventory();
        if (seed < 1 || seed > Inventory.getSelectionSize()) {
            return;
        }

        int slot = seed - 1;
        if (slot == inventory.selected) {
            NewItemMarker.clearOnSelect(inventory);
        }
        NewItemMarker.renderHotbarMarker(graphics, slot, itemStack, x, y);
    }
}
