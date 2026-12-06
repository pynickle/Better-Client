package com.euphony.better_client.mixin;

import com.euphony.better_client.screen.TrialSpawnerTimerRenderer;
import com.euphony.better_client.service.TimerHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.TrialSpawnerRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.euphony.better_client.BetterClient.config;

@Mixin(TrialSpawnerRenderer.class)
public class TrialSpawnerRendererMixin {
    @Shadow
    @Final
    private EntityRenderDispatcher entityRenderer;

    @Inject(method = "render(Lnet/minecraft/world/level/block/entity/TrialSpawnerBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("RETURN"))
    private void better_client$onRender(
            TrialSpawnerBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci) {
        if (!config.enableTrialSpawnerTimer) return;

        Level level = blockEntity.getLevel();
        if (level == null) {
            level = Minecraft.getInstance().level;
        }
        if (level == null) return;

        BlockPos pos = blockEntity.getBlockPos();
        if (config.highSensitivityMode) {
            TimerHandler.onSpawnerBlockUpdate(level, pos, blockEntity.getBlockState());
        }

        TrialSpawnerTimerRenderer.drawTimer(level, pos, poseStack, bufferSource, this.entityRenderer.camera);
    }
}
