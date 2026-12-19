package com.euphony.better_client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Lifecycle;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import static com.euphony.better_client.BetterClient.config;

@Mixin(WorldOpenFlows.class)
public class WorldOpenFlowsMixin {
    @ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true)
    private static Lifecycle better_client$alwaysStable(Lifecycle lifecycle) {
        if (config.isNoExperimentalWarningEnabled()) {
            return Lifecycle.stable();
        }
        return lifecycle;
    }

    @ModifyExpressionValue(
            method = "openWorldCheckWorldStemCompatibility",
            at =
            @At(
                    value = "INVOKE",
                    target =
                            "Lnet/minecraft/world/level/storage/WorldData;worldGenSettingsLifecycle()Lcom/mojang/serialization/Lifecycle;"))
    private Lifecycle better_client$alwaysReturnStableLifecycle(Lifecycle original) {
        if (config.isNoExperimentalWarningEnabled()) {
            return Lifecycle.stable();
        }
        return original;
    }
}
