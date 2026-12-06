package com.euphony.better_client.neoforge.client;

import com.euphony.better_client.BetterClient;
import com.euphony.better_client.client.command.ClientWeatherCommand;
import com.euphony.better_client.client.events.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.lifecycle.ClientStartedEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = BetterClient.MOD_ID, value = Dist.CLIENT)
public final class BCClientNeoforge {
    private BCClientNeoforge() {
    }

    @SubscribeEvent
    private static void onClientStarted(ClientStartedEvent event) {
        ClientLifecycleEvents.onClientStarted(event.getClient());
    }

    @SubscribeEvent
    private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        ClientWeatherCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    private static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLifecycleEvents.onClientTickStart(minecraft);
        ClientLevel level = minecraft.level;
        if (level != null) {
            ClientLifecycleEvents.onLevelTickStart(level);
        }
    }

    @SubscribeEvent
    private static void onClientTickPost(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            ClientLifecycleEvents.onLevelTickEnd(level);
        }
    }

    @SubscribeEvent
    private static void onItemTooltip(ItemTooltipEvent event) {
        ClientLifecycleEvents.onItemTooltip(
                event.getItemStack(), event.getToolTip(), event.getContext(), event.getFlags());
    }

    @SubscribeEvent
    private static void onKeyReleased(ScreenEvent.KeyReleased.Post event) {
        ClientLifecycleEvents.onScreenKeyReleased(Minecraft.getInstance(), event.getScreen(), event.getKeyEvent());
    }
}
