package com.euphony.better_client.mixin;

import com.euphony.better_client.service.ItemFrameVisibilityManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static com.euphony.better_client.BetterClient.config;

@Mixin(Entity.class)
public class EntityMixin {
    @Shadow
    private Level level;

    @Inject(method = "isInvisible", at = @At("RETURN"), cancellable = true)
    private void better_client$isInvisible(CallbackInfoReturnable<Boolean> cir) {
        if (!config.enableInvisibleItemFrame || !ItemFrameVisibilityManager.hasHiddenFrames()) {
            return;
        }

        if ((Object) this instanceof ItemFrame itemFrame && this.level != null && this.level.isClientSide()) {
            if (ItemFrameVisibilityManager.isFrameHidden(itemFrame.getPos())) {
                LocalPlayer player = Minecraft.getInstance().player;
                boolean reveal = player != null
                        && (player.isHolding(Items.ITEM_FRAME) || player.isHolding(Items.GLOW_ITEM_FRAME));
                cir.setReturnValue(!reveal);
            }
        }
    }

    @Inject(method = "isCurrentlyGlowing", at = @At("RETURN"), cancellable = true)
    private void better_client$makeDroppedEnderEyeGlowing(CallbackInfoReturnable<Boolean> cir) {
        if (config.enableDroppedGlowingEnderEye
                && (Object) this instanceof ItemEntity itemEntity
                && itemEntity.getItem().is(Items.ENDER_EYE)
                && itemEntity.level().isClientSide()) {
            cir.setReturnValue(true);
        }
    }
}
