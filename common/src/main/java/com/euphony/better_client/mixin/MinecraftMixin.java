package com.euphony.better_client.mixin;

import com.euphony.better_client.client.events.BiomeTitleEvent;
import com.euphony.better_client.client.events.BundlePanelEvent;
import com.euphony.better_client.client.events.ClickThroughEvent;
import com.euphony.better_client.client.events.TradingHudEvent;
import com.euphony.better_client.client.renderer.PotionBarRenderer;
import com.euphony.better_client.service.ChatHistoryManager;
import com.euphony.better_client.service.NewItemMarker;
import com.euphony.better_client.service.TimerHandler;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.euphony.better_client.BetterClient.config;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    @Final
    private SoundManager soundManager;

    @Shadow
    @Final
    public Options options;

    @Shadow
    @Nullable
    public HitResult hitResult;

    @Shadow
    @Nullable
    public LocalPlayer player;

    @Shadow
    @Nullable
    public ClientLevel level;

    @Inject(
            method = "pauseGame",
            at =
            @At(
                    value = "INVOKE",
                    target =
                            "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V",
                    ordinal = 0))
    private void better_client$onPauseGame(boolean suppressPauseMenuIfWeReallyArePausing, CallbackInfo ci) {
        if (config.enableMusicPause) {
            if (config.pauseUiSound) {
                this.soundManager.pauseAllExcept();
            } else {
                this.soundManager.pauseAllExcept(SoundSource.UI);
            }
        }
    }

    @Inject(method = "setLevel(Lnet/minecraft/client/multiplayer/ClientLevel;)V", at = @At("HEAD"), remap = false)
    private void better_client$saveChatBeforeLevelChange(ClientLevel level, CallbackInfo ci) {
        ChatHistoryManager.saveCurrentSession();
        if (level == null) {
            NewItemMarker.clearAll();
            BiomeTitleEvent.reset();
            TradingHudEvent.reset();
            PotionBarRenderer.reset();
        }
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void better_client$saveChatBeforeDisconnect(
            Screen screen, boolean keepResourcePacks, boolean stopSound, CallbackInfo ci) {
        ChatHistoryManager.handleDisconnect();
        NewItemMarker.clearAll();
        BiomeTitleEvent.reset();
        TimerHandler.clearAll();
        TradingHudEvent.reset();
        PotionBarRenderer.reset();
        BundlePanelEvent.clearHeldInput();
    }

    @Inject(method = "startUseItem", at = @At("HEAD"))
    private void better_client$clickThroughRedirect(CallbackInfo ci) {
        if (this.player != null && this.level != null) {
            this.hitResult = ClickThroughEvent.redirectHitResult(this.hitResult, this.player, this.level);
        }
    }

    @ModifyExpressionValue(
            method = "shouldEntityAppearGlowing",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isCurrentlyGlowing()Z"))
    private boolean better_client$seenByEyeOfTheForestThenGlow(boolean original, Entity entity) {
        return config.enableGlowingEnderEye ? entity.getType() == EntityType.EYE_OF_ENDER || original : original;
    }
}
