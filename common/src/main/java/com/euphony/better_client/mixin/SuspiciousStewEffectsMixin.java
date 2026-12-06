package com.euphony.better_client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.SuspiciousStewItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import static com.euphony.better_client.BetterClient.config;

@Mixin(SuspiciousStewItem.class)
public class SuspiciousStewEffectsMixin {
    @ModifyExpressionValue(
            method = "appendHoverText",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/TooltipFlag;isCreative()Z"))
    private boolean better_client$modifyIsCreative(boolean original) {
        if (!config.enableSuspiciousStewTooltip) return original;
        return true;
    }
}
