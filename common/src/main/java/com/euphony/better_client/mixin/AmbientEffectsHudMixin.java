package com.euphony.better_client.mixin;

import com.euphony.better_client.service.AmbientEffectVisibility;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Hud.class)
public class AmbientEffectsHudMixin {
    @WrapOperation(
            method = "extractEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/effect/MobEffectInstance;showIcon()Z"))
    private boolean better_client$hideAmbientEffectIcons(MobEffectInstance instance, Operation<Boolean> original) {
        return original.call(instance) && !AmbientEffectVisibility.shouldHideHudIcon(instance);
    }
}
