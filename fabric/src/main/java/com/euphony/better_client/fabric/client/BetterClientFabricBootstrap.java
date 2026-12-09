package com.euphony.better_client.fabric.client;

import com.euphony.better_client.client.command.ClientWeatherCommand;
import com.euphony.better_client.client.events.BiomeTitleEvent;
import com.euphony.better_client.client.events.ClientLifecycleEvents;
import com.euphony.better_client.client.property.AxolotlBucketVariant;
import com.euphony.better_client.client.renderer.PotionBarRenderer;
import com.euphony.better_client.client.renderer.TotemBarRenderer;
import com.euphony.better_client.client.renderer.TradingHudRenderer;
import com.euphony.better_client.keymapping.BCKeyMappings;
import com.euphony.better_client.utils.Utils;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;

public final class BetterClientFabricBootstrap {
    private BetterClientFabricBootstrap() {
    }

    public static void initClient() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(
                ClientLifecycleEvents::onClientStarted);
        registerHud();
        registerItemProperties();
        registerKeyMappings();
        registerCommands();
        registerScreenCallbacks();
        registerClientEvents();
    }

    private static void registerHud() {
        HudElementRegistry.addFirst(Utils.prefix("biome_title"), BiomeTitleEvent::renderBiomeInfo);
        HudElementRegistry.addFirst(Utils.prefix("trading_hud"), TradingHudRenderer::renderHud);
        HudElementRegistry.addFirst(Utils.prefix("totem_bar"), TotemBarRenderer::render);
        HudElementRegistry.addFirst(Utils.prefix("potion_bar"), PotionBarRenderer::render);
    }

    private static void registerItemProperties() {
        Registry.register(
                BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE,
                Utils.prefix("variant"),
                AxolotlBucketVariant.TYPE);
    }

    private static void registerKeyMappings() {
        KeyMappingHelper.registerKeyMapping(BCKeyMappings.bundleUp());
        KeyMappingHelper.registerKeyMapping(BCKeyMappings.fullBrightnessToggle());
        KeyMappingHelper.registerKeyMapping(BCKeyMappings.itemFrameInvisibilityToggle());
        KeyMappingHelper.registerKeyMapping(BCKeyMappings.clickThroughToggle());
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, buildContext) -> ClientWeatherCommand.register(dispatcher));
    }

    private static void registerScreenCallbacks() {
        ScreenEvents.BEFORE_INIT.register(
                (client, screen, width, height) -> ScreenKeyboardEvents.afterKeyRelease(screen)
                        .register((registeredScreen, keyEvent) ->
                                ClientLifecycleEvents.onScreenKeyReleased(
                                        Minecraft.getInstance(), registeredScreen, keyEvent)));
    }

    private static void registerClientEvents() {
        ClientTickEvents.START_CLIENT_TICK.register(ClientLifecycleEvents::onClientTickStart);
        ClientTickEvents.START_LEVEL_TICK.register(ClientLifecycleEvents::onLevelTickStart);
        ClientTickEvents.END_LEVEL_TICK.register(ClientLifecycleEvents::onLevelTickEnd);
        ItemTooltipCallback.EVENT.register(
                (stack, context, type, lines) -> ClientLifecycleEvents.onItemTooltip(stack, lines, context, type));
    }
}
