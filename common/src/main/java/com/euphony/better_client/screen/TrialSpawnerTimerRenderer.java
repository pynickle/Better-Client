package com.euphony.better_client.screen;

import com.euphony.better_client.service.TimerHandler;
import com.euphony.better_client.utils.TimeUtils;
import com.euphony.better_client.utils.records.Timer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import static com.euphony.better_client.BetterClient.config;

public class TrialSpawnerTimerRenderer {
    private static final Map<Timer, CachedTimerText> TEXT_CACHE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Quaternionf REUSABLE_ROTATION = new Quaternionf();

    public static void drawTimer(
            Level level, BlockPos pos, PoseStack poseStack, MultiBufferSource bufferSource, Camera camera) {
        if (!config.enableTrialSpawnerTimer) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || level == null) return;

        Timer timer = TimerHandler.getTimer(level, pos);
        if (timer == null) return;

        long currentTime = level.getGameTime();
        long remainingTicks = timer.getRemainingTicks(currentTime);

        if (remainingTicks == 0) {
            TimerHandler.deleteTimer(level, pos);
            return;
        }

        CachedTimerText cachedText = getCachedTimerText(timer, remainingTicks, minecraft.font);
        int color = calculateTimerColor(timer, currentTime);

        drawTextAboveBlock(minecraft.font, cachedText, color, poseStack, bufferSource, camera);
    }

    private static void drawTextAboveBlock(
            Font font,
            CachedTimerText text,
            int color,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            Camera camera) {
        poseStack.pushPose();

        float yRot = camera.getYRot();
        float xRot = camera.getXRot();

        REUSABLE_ROTATION.rotationYXZ((float) (-Math.PI) / 180 * (yRot - 180F), (float) Math.PI / 180 * -xRot, 0.0f);
        poseStack.mulPose(REUSABLE_ROTATION);

        Matrix4f matrix4f = poseStack.last().pose();
        matrix4f.rotate((float) Math.PI, 0.0F, 1.0F, 0.0F);
        matrix4f.scale(-0.025F, -0.025F, -0.025F);

        matrix4f.translateLocal(0.5f, 1f, 0.5f);
        matrix4f.translate(1.0F - text.width() / 2.0F, -9F, 0.0F);

        font.drawInBatch(
                text.visualOrder(),
                0.5F,
                0.5F,
                color,
                config.enableDropShadow,
                matrix4f,
                bufferSource,
                getDisplayMode(),
                0,
                15728880);

        poseStack.popPose();
    }

    private static Font.DisplayMode getDisplayMode() {
        return config.timerSeenThroughWalls ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL;
    }

    private static int calculateTimerColor(Timer timer, long currentTime) {
        if (!config.enableDynamicTimerColor) return config.timerColor;

        double progress = timer.getProgress(currentTime);
        if (progress < 0.25) {
            return 0xFFFF0000;
        } else if (progress < 0.5) {
            return 0xFFFF8000;
        } else if (progress < 0.75) {
            return 0xFFFFFF00;
        } else {
            return 0xFF00FF00;
        }
    }

    private static CachedTimerText getCachedTimerText(Timer timer, long remainingTicks, Font font) {
        long remainingSeconds = TimeUtils.ticksToSeconds(remainingTicks);
        CachedTimerText cached = TEXT_CACHE.get(timer);
        if (cached != null && cached.remainingSeconds() == remainingSeconds && cached.font() == font) {
            return cached;
        }

        String formatted = TimeUtils.formatTicks(remainingTicks);
        FormattedCharSequence visualOrder = Component.literal(formatted).getVisualOrderText();
        int width = font.width(formatted);
        CachedTimerText next = new CachedTimerText(remainingSeconds, font, visualOrder, width);
        TEXT_CACHE.put(timer, next);
        return next;
    }

    private record CachedTimerText(long remainingSeconds, Font font, FormattedCharSequence visualOrder, int width) {
    }
}
