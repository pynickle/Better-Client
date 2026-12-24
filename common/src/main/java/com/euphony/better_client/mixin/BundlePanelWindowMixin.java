package com.euphony.better_client.mixin;

import com.euphony.better_client.client.events.BundlePanelEvent;
import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class BundlePanelWindowMixin {
    @Inject(method = "onFocus", at = @At("HEAD"))
    private void better_client$clearBundlePanelInputsOnBlur(boolean focused, CallbackInfo ci) {
        BundlePanelEvent.onWindowFocusChanged(focused);
    }

    @Inject(method = "onIconified", at = @At("HEAD"))
    private void better_client$clearBundlePanelInputsOnIconify(boolean iconified, CallbackInfo ci) {
        if (iconified) {
            BundlePanelEvent.onWindowFocusChanged(false);
        }
    }
}
