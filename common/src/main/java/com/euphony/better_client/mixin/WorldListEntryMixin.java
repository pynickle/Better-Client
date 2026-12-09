package com.euphony.better_client.mixin;

import com.euphony.better_client.api.IHasPlayTime;
import com.euphony.better_client.utils.Utils;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

import static com.euphony.better_client.BetterClient.config;

@Mixin(WorldSelectionList.WorldListEntry.class)
public class WorldListEntryMixin {
    @Unique
    private static final ResourceLocation WORLD_PLAY_TIME_ICON = Utils.prefix("textures/gui/world_play_time.png");

    @Unique
    private Component better_client$cachedPlayTimeText;

    @Unique
    private int better_client$cachedPlayTimeTicks = Integer.MIN_VALUE;

    @Shadow
    @Final
    private LevelSummary summary;

    @ModifyExpressionValue(
            method = "getNarration",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/LevelSummary;isExperimental()Z"))
    private boolean better_client$disableExperimentalWarning(boolean original) {
        if (config.isNoExperimentalWarningEnabled() && !config.enableExperimentalDisplay) {
            return false;
        }
        return original;
    }

    @Redirect(
            method = "render",
            at =
            @At(
                    value = "INVOKE",
                    target =
                            "Lnet/minecraft/world/level/storage/LevelSummary;getInfo()Lnet/minecraft/network/chat/Component;"))
    private Component better_client$modifyInfo(LevelSummary levelSummary) {
        if (config.isNoExperimentalWarningEnabled() && !config.enableExperimentalDisplay) {
            if (levelSummary.info == null) {
                levelSummary.info = this.better_client$createInfo(levelSummary);
            }

            return levelSummary.info;
        }
        return levelSummary.getInfo();
    }

    @Unique
    private Component better_client$createInfo(LevelSummary levelSummary) {
        if (levelSummary.isLocked()) {
            return Component.translatable("selectWorld.locked").withStyle(ChatFormatting.RED);
        } else if (levelSummary.requiresManualConversion()) {
            return Component.translatable("selectWorld.conversion").withStyle(ChatFormatting.RED);
        } else if (!levelSummary.isCompatible()) {
            return Component.translatable("selectWorld.incompatible.info", levelSummary.getWorldVersionName())
                    .withStyle(ChatFormatting.RED);
        } else {
            MutableComponent mutableComponent = levelSummary.isHardcore()
                    ? Component.empty()
                    .append(Component.translatable("gameMode.hardcore").withColor(-65536))
                    : Component.translatable(
                    "gameMode." + levelSummary.getGameMode().getName());
            if (levelSummary.hasCommands()) {
                mutableComponent.append(", ").append(Component.translatable("selectWorld.commands"));
            }

            MutableComponent mutableComponent2 = levelSummary.getWorldVersionName();
            MutableComponent mutableComponent3 = Component.literal(", ")
                    .append(Component.translatable("selectWorld.version"))
                    .append(CommonComponents.SPACE);
            if (levelSummary.shouldBackup()) {
                mutableComponent3.append(mutableComponent2.withStyle(
                        levelSummary.isDowngrade() ? ChatFormatting.RED : ChatFormatting.ITALIC));
            } else {
                mutableComponent3.append(mutableComponent2);
            }

            mutableComponent.append(mutableComponent3);
            return mutableComponent;
        }
    }

    @Inject(at = @At("TAIL"), method = "render")
    private void better_client$extractPlayTime(
            GuiGraphics graphics,
            int index,
            int top,
            int left,
            int width,
            int height,
            int mouseX,
            int mouseY,
            boolean hovering,
            float partialTick,
            CallbackInfo ci) {
        if (!config.enableWorldPlayTime) return;

        if (!(this.summary instanceof IHasPlayTime hasPlayTime)) return;
        int ticks = hasPlayTime.better_client$getPlayTimeTicks();
        if (ticks <= 0) return;

        if (this.better_client$cachedPlayTimeText == null || this.better_client$cachedPlayTimeTicks != ticks) {
            double hours = ticks / 72000.0;
            String hourText = hours >= 100.0 ? String.valueOf((int) hours) : String.format(Locale.US, "%.1f", hours);
            this.better_client$cachedPlayTimeText =
                    Component.translatable("message.world_play_time", Component.literal(hourText));
            this.better_client$cachedPlayTimeTicks = ticks;
        }
        Component component = this.better_client$cachedPlayTimeText;

        Minecraft mc = Minecraft.getInstance();
        int textWidth = mc.font.width(component);
        if (textWidth == 0) return;

        int iconSize = 9;
        int spacing = 2;
        int totalWidth = iconSize + spacing + textWidth;
        int renderX = left + width - totalWidth - 4;
        int renderY = top;
        int color = FastColor.ARGB32.opaque(config.worldPlayTimeColor);
        float red = FastColor.ARGB32.red(color) / 255.0F;
        float green = FastColor.ARGB32.green(color) / 255.0F;
        float blue = FastColor.ARGB32.blue(color) / 255.0F;

        graphics.setColor(red, green, blue, 1.0F);
        graphics.blit(
                WORLD_PLAY_TIME_ICON,
                renderX,
                renderY,
                0,
                0,
                iconSize,
                iconSize,
                iconSize,
                iconSize);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.drawString(mc.font, component, renderX + iconSize + spacing, renderY + 1, color, false);
    }
}
