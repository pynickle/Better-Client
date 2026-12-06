package com.euphony.better_client.client.events;

import com.euphony.better_client.utils.Utils;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import static com.euphony.better_client.BetterClient.config;

public final class ItemPropertiesEvent {
    private ItemPropertiesEvent() {
    }

    public static void register() {
        ItemProperties.register(Items.AXOLOTL_BUCKET, Utils.prefix("variant"), (stack, level, entity, seed) -> {
            if (!config.enableAxolotlBucketFix) {
                return 0.0F;
            }

            int axolotlType = 0;
            DataComponentMap components = stack.getComponents();
            if (components.has(DataComponents.BUCKET_ENTITY_DATA)) {
                CustomData customData = components.get(DataComponents.BUCKET_ENTITY_DATA);
                if (customData != null) {
                    axolotlType = customData.copyTag().getInt("Variant");
                }
            }
            return axolotlType * 0.01F + 0.0001F;
        });
    }
}
