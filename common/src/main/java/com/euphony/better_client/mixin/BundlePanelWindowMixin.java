package com.euphony.better_client.mixin;

import com.euphony.better_client.client.events.BundlePanelEvent;
import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class BundlePanelWindowMixin {
    @Shadow @Final private long handle;

    @Inject(method = "onFocus", at = @At("HEAD"))
    private void better_client$clearBundlePanelInputsOnBlur(long window, boolean focused, CallbackInfo ci) {
        if (window == this.handle) BundlePanelEvent.onWindowFocusChanged(window, focused);
    }

    @Inject(method = "onIconify", at = @At("HEAD"))
    private void better_client$clearBundlePanelInputsOnIconify(long window, boolean iconified, CallbackInfo ci) {
        if (window == this.handle && iconified) {
            BundlePanelEvent.onWindowFocusChanged(window, false);
        }
    }
}
