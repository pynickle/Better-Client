package com.euphony.better_client.mixin;

import com.euphony.better_client.platform.Platform;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.euphony.better_client.BetterClient.config;

/**
 * Restores food and experience bars hidden by mounted HUD elements on 1.21.1.
 */
@Mixin(Gui.class)
public abstract class MountedBarsHudMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private @Nullable Player getCameraPlayer() {
        throw new AssertionError();
    }

    @Shadow
    private @Nullable LivingEntity getPlayerVehicleWithHealth() {
        throw new AssertionError();
    }

    @Shadow
    private int getVehicleMaxHearts(@Nullable LivingEntity vehicle) {
        throw new AssertionError();
    }

    @Shadow
    private void renderFood(GuiGraphics guiGraphics, Player player, int y, int x) {
        throw new AssertionError();
    }

    @Unique
    private boolean better_client$shouldShowJumpMeter(@Nullable PlayerRideableJumping jumpableVehicle) {
        if (jumpableVehicle == null || this.minecraft.player == null) {
            return false;
        }
        return this.minecraft.player.getJumpRidingScale() > 0.0F || jumpableVehicle.getJumpCooldown() > 0;
    }

    @Inject(method = "renderVehicleHealth", at = @At("TAIL"))
    private void better_client$renderFoodWhileMounted(GuiGraphics guiGraphics, CallbackInfo ci) {
        if (!config.isFoodBarWhileMountedEnabled()
                || this.minecraft.gameMode == null
                || !this.minecraft.gameMode.canHurtPlayer()) {
            return;
        }

        Player player = this.getCameraPlayer();
        if (player == null) {
            return;
        }

        int vehicleHearts = this.getVehicleMaxHearts(this.getPlayerVehicleWithHealth());
        if (vehicleHearts <= 0) {
            return;
        }

        int vehicleRows = (int) Math.ceil(vehicleHearts / 10.0);
        int foodY = guiGraphics.guiHeight() - 39 - vehicleRows * 10;
        int xRight = guiGraphics.guiWidth() / 2 + 91;
        this.renderFood(guiGraphics, player, foodY, xRight);
        Platform.addRightStatusBarHeight(10);
    }

    @ModifyReturnValue(method = "getVisibleVehicleHeartRows", at = @At("RETURN"))
    private int better_client$raiseAirBubblesWhileMounted(int original) {
        if (config.isFoodBarWhileMountedEnabled() && original > 0) {
            return original + 1;
        }
        return original;
    }

    @ModifyExpressionValue(
            method = "isExperienceBarVisible",
            at = @At(
                    value = "INVOKE",
                    target =
                            "Lnet/minecraft/client/player/LocalPlayer;jumpableVehicle()Lnet/minecraft/world/entity/PlayerRideableJumping;"))
    private @Nullable PlayerRideableJumping better_client$keepExperienceLevelWhileMounted(
            @Nullable PlayerRideableJumping jumpableVehicle) {
        if (config.isExperienceBarWhileMountedEnabled() && !this.better_client$shouldShowJumpMeter(jumpableVehicle)) {
            return null;
        }
        return jumpableVehicle;
    }

    @ModifyExpressionValue(
            method = "renderHotbarAndDecorations",
            at = @At(
                    value = "INVOKE",
                    target =
                            "Lnet/minecraft/client/player/LocalPlayer;jumpableVehicle()Lnet/minecraft/world/entity/PlayerRideableJumping;"),
            require = 0)
    private @Nullable PlayerRideableJumping better_client$keepExperienceBarWhileMounted(
            @Nullable PlayerRideableJumping jumpableVehicle) {
        if (config.isExperienceBarWhileMountedEnabled() && !this.better_client$shouldShowJumpMeter(jumpableVehicle)) {
            return null;
        }
        return jumpableVehicle;
    }
}
