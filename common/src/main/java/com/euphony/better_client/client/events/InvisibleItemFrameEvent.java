package com.euphony.better_client.client.events;

import com.euphony.better_client.keymapping.BCKeyMappings;
import com.euphony.better_client.service.ItemFrameVisibilityManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;

import static com.euphony.better_client.BetterClient.config;

public class InvisibleItemFrameEvent {
    private static boolean wasKeyPressed = false;

    public static void clientLevelPre(ClientLevel clientLevel) {
        if (!config.enableInvisibleItemFrame) {
            wasKeyPressed = false;
            return;
        }

        boolean isKeyPressed = BCKeyMappings.itemFrameInvisibilityToggle().isDown();
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (minecraft.gui.screen() != null
                || player == null
                || player.isSpectator()
                || !player.getItemInHand(player.getUsedItemHand()).isEmpty()
                || !(minecraft.crosshairPickEntity instanceof ItemFrame)) {
            wasKeyPressed = isKeyPressed;
            return;
        }

        if (isKeyPressed && !wasKeyPressed) {
            invisibleItemFrameToggle(minecraft);
        }

        wasKeyPressed = isKeyPressed;
    }

    public static void invisibleItemFrameToggle(Minecraft minecraft) {
        if (minecraft.crosshairPickEntity instanceof ItemFrame frame) {
            ItemFrameVisibilityManager.toggleFrameVisibility(frame.getPos());
        }
    }
}
