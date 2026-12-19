package com.euphony.better_client.mixin;

import com.euphony.better_client.api.IHasPlayTime;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Dynamic;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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
        File dir = statsDir.toFile();
        if (!dir.isDirectory()) return;

        File[] files = dir.listFiles((_, name) -> name.endsWith(".json"));
        if (files == null || files.length == 0) return;

        long totalTicks = 0L;
        for (File file : files) {
            try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (parsed == null || !parsed.isJsonObject()) continue;
                JsonObject stats = parsed.getAsJsonObject().getAsJsonObject("stats");
                if (stats == null) continue;
                JsonObject custom = stats.getAsJsonObject("minecraft:custom");
                if (custom != null && custom.has("minecraft:play_time")) {
                    totalTicks += Math.max(0L, custom.get("minecraft:play_time").getAsLong());
                }
            } catch (Exception ignored) {
                // Ignore malformed statistics files.
            }
        }

        if (totalTicks > 0L) {
            playTimeSummary.better_client$setPlayTimeTicks((int) Math.min(Integer.MAX_VALUE, totalTicks));
        }
    }
}
