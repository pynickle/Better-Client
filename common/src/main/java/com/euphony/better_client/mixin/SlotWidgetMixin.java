package com.euphony.better_client.mixin;

import com.euphony.better_client.service.NewItemMarker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin extends AbstractWidget {
    @Shadow
    @Final
    private Slot slot;

    protected SlotWidgetMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Inject(
            method = "extractTooltipForNextRenderPass",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget;updateTooltip()V"))
    private void better_client$clearHoveredMarker(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (this.slot.hasItem()) {
            NewItemMarker.clearOnHover(this.slot);
        }
    }

    @Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
    private void better_client$renderNewItemMarker(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (this.slot.isActive() && NewItemMarker.isPlayerInventorySlot(this.slot)) {
            NewItemMarker.renderSlotMarker(graphics, this.slot, this.getX() + 1, this.getY() + 1);
        }
    }
}
