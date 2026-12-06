package com.euphony.better_client.utils.mc;

import com.euphony.better_client.utils.StringUtils;
import com.euphony.better_client.utils.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Util;
import net.minecraft.world.level.biome.Biome;

public class BiomeUtils {

    private BiomeUtils() {
    }

    public static String snakeCaseToTitle(String snakeCaseText) {
        return StringUtils.toTitleCase(snakeCaseText);
    }

    public static String getModDisplayName(Identifier location) {
        String modId = location.getNamespace();
        String displayName = Utils.getModDisplayName(modId);
        return displayName != null ? displayName : snakeCaseToTitle(modId);
    }

    public static Component createBiomeDisplayComponent(ResourceKey<Biome> key, boolean enableModName) {
        Identifier location = key.identifier();
        String translationKey = Util.makeDescriptionId("biome", location);
        MutableComponent biomeName = Component.translatable(translationKey);

        String displayedText = biomeName.getString();
        if (displayedText.equals(translationKey)) {
            biomeName = Component.literal(snakeCaseToTitle(location.getPath()));
        }

        if (enableModName) {
            String modName = getModDisplayName(location);
            biomeName = biomeName.append(Component.literal(" (" + modName + ")"));
        }

        return biomeName;
    }
}
