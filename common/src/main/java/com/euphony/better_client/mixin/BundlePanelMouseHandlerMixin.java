package com.euphony.better_client.mixin;

import com.euphony.better_client.client.events.BundlePanelEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class BundlePanelMouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "onButton", at = @At("HEAD"))
    private void better_client$trackBundlePanelMouse(long handle, MouseButtonInfo rawButtonInfo, int action, CallbackInfo ci) {
        if (handle != 0L && handle == this.minecraft.getWindow().handle()) {
            BundlePanelEvent.onMouseButtonInput(action, rawButtonInfo.button());
        }
    }
}
