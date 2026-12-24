package com.euphony.better_client.mixin;

import com.euphony.better_client.client.events.BundlePanelEvent;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class BundlePanelKeyboardHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"))
    private void better_client$trackBundlePanelKey(long handle, int action, KeyEvent event, CallbackInfo ci) {
        if (handle != 0L && handle == this.minecraft.getWindow().handle()) {
            BundlePanelEvent.onKeyInput(action, event.key());
        }
    }
}
