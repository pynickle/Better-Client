package com.euphony.better_client.mixin;

import com.euphony.better_client.service.ClientWeatherHandler;
import com.euphony.better_client.utils.enums.ClientWeather;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import static com.euphony.better_client.BetterClient.config;

@Mixin(Level.class)
public class LevelMixin {
    @ModifyReturnValue(method = "getRainLevel", at = @At("RETURN"))
    private float better_client$getRainLevel(float original) {
        if (!config.enableClientWeather || !((Level) (Object) this).isClientSide()) {
            return original;
        }

        return switch (ClientWeatherHandler.getMode()) {
            case CLEAR -> 0f;
            case RAIN, THUNDER -> 1f;
            case OFF -> original;
        };
    }

    @ModifyReturnValue(method = "getThunderLevel", at = @At("RETURN"))
    private float better_client$getThunderLevel(float original) {
        if (!config.enableClientWeather || !((Level) (Object) this).isClientSide()) {
            return original;
        }

        return switch (ClientWeatherHandler.getMode()) {
            case CLEAR, RAIN -> 0f;
            case THUNDER -> 1f;
            case OFF -> original;
        };
    }
}
