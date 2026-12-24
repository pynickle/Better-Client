package com.euphony.better_client.client.events;

import com.euphony.better_client.utils.Utils;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

import static com.euphony.better_client.BetterClient.config;

public final class ItemPropertiesEvent {
    private static final String VARIANT_TAG = "Variant";

    private ItemPropertiesEvent() {
    }

    public static void register() {
        ItemProperties.register(Items.AXOLOTL_BUCKET, Utils.prefix("variant"), (stack, level, entity, seed) -> {
            boolean enabled = config.enableAxolotlBucketFix;
            return getAxolotlBucketVariantProperty(
                    enabled ? stack.get(DataComponents.BUCKET_ENTITY_DATA) : null,
                    enabled);
        });
    }

    @SuppressWarnings("deprecation")
    static float getAxolotlBucketVariantProperty(@Nullable CustomData customData, boolean enabled) {
        if (!enabled) {
            return 0.0F;
        }

        int axolotlType = 0;
        if (customData != null && !customData.isEmpty()) {
            // Read-only access avoids deep-copying the entire entity CompoundTag every render frame.
            axolotlType = customData.getUnsafe().getInt(VARIANT_TAG);
        }
        return axolotlType * 0.01F + 0.0001F;
    }
}
