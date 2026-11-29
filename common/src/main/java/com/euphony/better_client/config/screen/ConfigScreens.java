package com.euphony.better_client.config.screen;

import com.euphony.better_client.platform.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.net.URI;

public final class ConfigScreens {
    private static final String YACL_LINK = "https://modrinth.com/mod/yacl";

    private ConfigScreens() {}

    public static Screen open(Screen parent) {
        if (canOpenYaclScreen()) {
            return new YACLConfigScreen(parent);
        }
        return missingYaclScreen(parent);
    }

    private static boolean canOpenYaclScreen() {
        if (!Platform.isModLoaded("yet_another_config_lib_v3")) {
            return false;
        }
        if (Platform.isNeoForge()) {
            return true;
        }
        return Platform.isFabric()
                && (Platform.isModLoaded("modmenu")
                        || (Platform.isModLoaded("catalogue") && Platform.isModLoaded("menulogue")));
    }

    private static Screen missingYaclScreen(Screen parent) {
        Minecraft minecraft = Minecraft.getInstance();
        return new ConfirmScreen(
                clicked -> {
                    if (clicked) ConfirmLinkScreen.confirmLinkNow(parent, URI.create(YACL_LINK));
                    else minecraft.gui.setScreen(parent);
                },
                Component.translatable("text.better_client.help.missing"),
                Component.translatable("text.better_client.desc.help.missing"),
                Component.translatable("gui.continue"),
                Component.translatable("gui.back"));
    }
}
