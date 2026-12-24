package com.euphony.better_client.mixin;

import com.euphony.better_client.api.IHasPlayTime;
import com.euphony.better_client.service.WorldPlayTimeReader;
import com.mojang.serialization.Dynamic;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;

import static com.euphony.better_client.BetterClient.config;

@Mixin(LevelStorageSource.class)
public class LevelStorageSourceMixin {
    @Inject(at = @At("RETURN"), method = "makeLevelSummary")
    private void better_client$onMakeLevelSummary(
            Dynamic<?> dataTag,
            LevelStorageSource.LevelDirectory levelDirectory,
            boolean locked,
            int dataVersion,
            CallbackInfoReturnable<LevelSummary> cir) {
        if (!config.enableWorldPlayTime) return;

        LevelSummary summary = cir.getReturnValue();
        if (!(summary instanceof IHasPlayTime playTimeSummary)) return;

        Path statsDir = levelDirectory.resourcePath(LevelResource.PLAYER_STATS_DIR);
        int totalTicks = WorldPlayTimeReader.readTotalPlayTimeTicks(statsDir);
        if (totalTicks > 0) {
            playTimeSummary.better_client$setPlayTimeTicks(totalTicks);
        }
    }
}
