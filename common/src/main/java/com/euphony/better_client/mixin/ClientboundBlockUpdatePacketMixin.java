package com.euphony.better_client.mixin;

import com.euphony.better_client.service.TimerHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TrialSpawnerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.euphony.better_client.BetterClient.config;

@Mixin(ClientboundBlockUpdatePacket.class)
public abstract class ClientboundBlockUpdatePacketMixin {
    @Shadow
    public abstract BlockPos getPos();

    @Shadow
    public abstract BlockState getBlockState();

    @Inject(method = "handle(Lnet/minecraft/network/protocol/game/ClientGamePacketListener;)V", at = @At("HEAD"))
    private void better_client$onBlockUpdate(ClientGamePacketListener listener, CallbackInfo ci) {
        if (!config.enableTrialSpawnerTimer) {
            return;
        }

        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        BlockState blockState = getBlockState();
        if (blockState.getBlock() instanceof TrialSpawnerBlock) {
            TimerHandler.onSpawnerBlockUpdate(level, getPos(), blockState);
        } else if (TimerHandler.hasAnyTimers()) {
            TimerHandler.deleteTimer(level, getPos());
        }
    }
}
