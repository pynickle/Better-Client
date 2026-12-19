package com.euphony.better_client.client.events;

import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import static com.euphony.better_client.BetterClient.config;

public class FasterClimbingEvent {
    private static final double DEG_TO_RAD = Math.PI / 180.0;

    public static void playerPre(Player player) {
        if (!config.enableFasterClimbing || !player.level().isClientSide() || !player.onClimbable()) {
            return;
        }

        boolean isScaffolding = player.getInBlockState().is(Blocks.SCAFFOLDING);
        if ((!player.isCrouching() && !isScaffolding) || (config.enableScaffolding && isScaffolding)) {
            float pitch = player.getXRot();
            if (config.enableFasterDownward && pitch > 0 && player.zza == 0) {
                moveVertically(player, -computeSpeed(pitch));
            } else if (config.enableFasterUpward && pitch < 0 && (player.zza > 0 || player.isJumping())) {
                moveVertically(player, computeSpeed(pitch));
            }
        }
    }

    private static float computeSpeed(float pitch) {
        return (float) (Math.sin(Math.abs(pitch * DEG_TO_RAD)) * config.speedMultiplier / 10.0);
    }

    private static void moveVertically(Player player, float dy) {
        player.move(MoverType.SELF, new Vec3(0, dy, 0));
    }
}
