package com.euphony.better_client.mixin;

import com.euphony.better_client.client.events.BundlePanelEvent;
import com.euphony.better_client.screen.BundlePanelScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class BundlePanelInventoryScreenMixin extends Screen {
    protected BundlePanelInventoryScreenMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void better_client$registerSearch(CallbackInfo ci) {
        BundlePanelScreen panel = BundlePanelEvent.panel((InventoryScreen) (Object) this);
        if (panel != null) addWidget(panel.searchField());
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void better_client$renderReplacement(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        InventoryScreen screen = (InventoryScreen) (Object) this;
        BundlePanelScreen panel = BundlePanelEvent.panel(screen);
        if (panel != null && panel.replacesInventory()) {
            screen.extractBackground(graphics);
            panel.render(graphics, false);
            graphics.nextStratum();
            screen.extractCarriedItem(graphics);
            ci.cancel();
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void better_client$renderSidebar(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        BundlePanelScreen panel = BundlePanelEvent.panel((InventoryScreen) (Object) this);
        if (panel != null) {
            panel.render(graphics, false);
            graphics.nextStratum();
            ((InventoryScreen) (Object) this).extractCarriedItem(graphics);
        }
    }

    @Inject(method = "containerTick", at = @At("TAIL"))
    private void better_client$tickPanel(CallbackInfo ci) {
        BundlePanelScreen panel = BundlePanelEvent.panel((InventoryScreen) (Object) this);
        if (panel != null) panel.tick();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        BundlePanelScreen panel = BundlePanelEvent.panel((InventoryScreen) (Object) this);
        if (panel != null && panel.mouseScrolled(x, y, sy)) return true;
        return super.mouseScrolled(x, y, sx, sy);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        BundlePanelScreen panel = BundlePanelEvent.panel((InventoryScreen) (Object) this);
        if (panel != null && panel.charTyped(event)) return true;
        return super.charTyped(event);
    }
}
