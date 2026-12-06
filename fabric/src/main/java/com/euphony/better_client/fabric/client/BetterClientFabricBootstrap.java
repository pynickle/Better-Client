package com.euphony.better_client.fabric.client;

import com.euphony.better_client.client.command.ClientWeatherCommand;
import com.euphony.better_client.client.events.BiomeTitleEvent;
import com.euphony.better_client.client.events.ClientLifecycleEvents;
import com.euphony.better_client.client.renderer.PotionBarRenderer;
import com.euphony.better_client.client.renderer.TotemBarRenderer;
import com.euphony.better_client.client.renderer.TradingHudRenderer;
import com.euphony.better_client.keymapping.BCKeyMappings;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;

public final class BetterClientFabricBootstrap {
    private BetterClientFabricBootstrap() {
    }

    public static void initClient() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(
                ClientLifecycleEvents::onClientStarted);
        registerHud();
        registerKeyMappings();
        registerCommands();
        registerScreenCallbacks();
        registerClientEvents();
    }

    private static void registerHud() {
        HudRenderCallback.EVENT.register((guiGraphics, deltaTracker) -> {
            BiomeTitleEvent.renderBiomeInfo(guiGraphics, deltaTracker);
            TradingHudRenderer.renderHud(guiGraphics, deltaTracker);
            TotemBarRenderer.render(guiGraphics, deltaTracker);
            PotionBarRenderer.render(guiGraphics, deltaTracker);
        });
    }

    private static void registerKeyMappings() {
        KeyBindingHelper.registerKeyBinding(BCKeyMappings.bundleUp());
        KeyBindingHelper.registerKeyBinding(BCKeyMappings.fullBrightnessToggle());
        KeyBindingHelper.registerKeyBinding(BCKeyMappings.itemFrameInvisibilityToggle());
        KeyBindingHelper.registerKeyBinding(BCKeyMappings.clickThroughToggle());
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, buildContext) -> ClientWeatherCommand.register(dispatcher));
    }

    private static void registerScreenCallbacks() {
        ScreenEvents.BEFORE_INIT.register(
                (client, screen, width, height) -> ScreenKeyboardEvents.afterKeyRelease(screen)
                        .register((registeredScreen, key, scancode, modifiers) ->
                                ClientLifecycleEvents.onScreenKeyReleased(
                                        Minecraft.getInstance(), registeredScreen, key, scancode, modifiers)));
    }

    private static void registerClientEvents() {
        ClientTickEvents.START_CLIENT_TICK.register(ClientLifecycleEvents::onClientTickStart);
        ClientTickEvents.START_WORLD_TICK.register(ClientLifecycleEvents::onLevelTickStart);
        ClientTickEvents.END_WORLD_TICK.register(ClientLifecycleEvents::onLevelTickEnd);
        ItemTooltipCallback.EVENT.register(
                (stack, context, type, lines) -> ClientLifecycleEvents.onItemTooltip(stack, lines, context, type));
    }
}
