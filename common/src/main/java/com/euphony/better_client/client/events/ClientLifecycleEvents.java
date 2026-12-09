package com.euphony.better_client.client.events;

import com.euphony.better_client.service.ChatHistoryManager;
import com.euphony.better_client.service.ItemFrameVisibilityManager;
import com.euphony.better_client.service.TutorialSkip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Shared client lifecycle dispatcher called by both Fabric and NeoForge entrypoints.
 */
public final class ClientLifecycleEvents {
    private static final TutorialSkip TUTORIAL_SKIP = new TutorialSkip();
    private static ClientLevel knownLevel;

    private ClientLifecycleEvents() {
    }

    public static void onClientStarted(Minecraft minecraft) {
        ItemPropertiesEvent.register();
        TUTORIAL_SKIP.trySkip(minecraft);
    }

    public static void onClientTickStart(Minecraft minecraft) {
        TUTORIAL_SKIP.trySkip(minecraft);
        BiomeTitleEvent.clientPre(minecraft);

        LocalPlayer player = minecraft.player;
        if (player != null) {
            FasterClimbingEvent.playerPre(player);
        }

        ChatHistoryManager.preloadPersistentStore();

        ClientLevel currentLevel = minecraft.level;
        if (currentLevel == knownLevel) {
            return;
        }

        ChatHistoryManager.handleLevelTransition(currentLevel);
        knownLevel = currentLevel;
        if (currentLevel != null) {
            ItemFrameVisibilityManager.clientLevelLoad(currentLevel);
            BiomeTitleEvent.clientLevelLoad(currentLevel);
        }
    }

    public static void onLevelTickStart(ClientLevel level) {
        FullBrightnessEvent.clientLevelPre(level);
        InvisibleItemFrameEvent.clientLevelPre(level);
        ClickThroughEvent.clientLevelPre(level);
    }

    public static void onLevelTickEnd(ClientLevel level) {
        TradingHudEvent.clientLevelPost(level);
    }

    public static void onItemTooltip(
            ItemStack stack, List<Component> lines, Item.TooltipContext context, TooltipFlag flags) {
        DurabilityTooltipEvent.tooltip(stack, lines, context, flags);
        CompassTooltipEvent.tooltip(stack, lines, context, flags);
    }

    public static void onScreenKeyReleased(Minecraft minecraft, Screen screen, int keyCode, int scanCode, int modifiers) {
        BundleUpEvent.bundleUp(minecraft, screen, keyCode, scanCode, modifiers);
    }
}
