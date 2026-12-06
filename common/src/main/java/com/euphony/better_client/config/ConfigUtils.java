package com.euphony.better_client.config;

import com.euphony.better_client.BetterClient;
import com.euphony.better_client.config.option.AutoAdaptMode;
import com.euphony.better_client.config.option.NewItemMarkerPosition;
import com.euphony.better_client.config.option.PotionBarPos;
import com.euphony.better_client.config.option.TotemBarRenderMode;
import com.euphony.better_client.config.option.TradingHudPos;
import com.euphony.better_client.utils.Utils;
import com.euphony.better_client.utils.enums.DescComponent;
import com.euphony.better_client.utils.enums.DurabilityTooltipStyle;
import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import dev.isxander.yacl3.api.controller.ValueFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.euphony.better_client.utils.StringUtils.toTitleCase;

public class ConfigUtils {
    public static final int IMG_WIDTH = 1920;
    public static final int IMG_HEIGHT = 991;

    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final Map<ResourceLocation, int[]> IMAGE_DIMENSIONS_CACHE = new HashMap<>();

    public static final ValueFormatter<TradingHudPos> TRADING_HUD_POS_VALUE_FORMATTER =
            value -> Component.literal(toTitleCase(value.name()));
    public static final ValueFormatter<DurabilityTooltipStyle> DURABILITY_TOOLTIP_STYLE_VALUE_FORMATTER =
            value -> Component.literal(toTitleCase(value.name()));
    public static final ValueFormatter<TotemBarRenderMode> TOTEM_BAR_RENDER_MODE_VALUE_FORMATTER =
            value -> Component.literal(toTitleCase(value.name()));
    public static final ValueFormatter<PotionBarPos> POTION_BAR_POS_VALUE_FORMATTER =
            value -> Component.literal(toTitleCase(value.name()));
    public static final ValueFormatter<NewItemMarkerPosition> NEW_ITEM_MARKER_POSITION_VALUE_FORMATTER =
            value -> Component.literal(toTitleCase(value.name()));
    public static final ValueFormatter<AutoAdaptMode> AUTO_ADAPT_MODE_VALUE_FORMATTER = value -> Component.translatable(
            String.format(
                    "yacl3.config.%s:config.autoAdaptMode.%s",
                    BetterClient.MOD_ID,
                    value.name().toLowerCase(Locale.ROOT)));

    public static ButtonOption.Builder getButtonOption(String name) {
        return ButtonOption.createBuilder()
                .name(getButtonOptionName(name))
                .description(OptionDescription.createBuilder()
                        .text(getDesc(name, null))
                        .build());
    }

    public static Option<Boolean> buildBooleanOption(
            String name, boolean defaultValue, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return getBooleanOption(name)
                .binding(defaultValue, getter, setter)
                .controller(TickBoxControllerBuilder::create)
                .build();
    }

    public static Option<Boolean> buildBooleanOption(
            String name, String image, boolean defaultValue, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return getBooleanOption(name, image)
                .binding(defaultValue, getter, setter)
                .controller(TickBoxControllerBuilder::create)
                .build();
    }

    public static Option.Builder<Boolean> getBooleanOption(String name) {
        return Option.<Boolean>createBuilder()
                .name(getOptionName(name))
                .description(OptionDescription.createBuilder()
                        .text(getDesc(name, null))
                        .build());
    }

    public static Option.Builder<Boolean> getBooleanOption(String name, String image) {
        int[] dimensions = getImageDimensions(Utils.prefix(String.format("config/%s.png", image)));
        return Option.<Boolean>createBuilder()
                .name(getOptionName(name))
                .description(OptionDescription.createBuilder()
                        .text(getDesc(name, null))
                        .image(getImage(image), dimensions[0], dimensions[1])
                        .build());
    }

    public static <T> Option.Builder<T> getGenericOption(String name) {
        return getGenericOption(name, (DescComponent) null);
    }

    public static <T> Option.Builder<T> getGenericOption(String name, DescComponent descComponent) {
        return Option.<T>createBuilder()
                .name(getOptionName(name))
                .description(OptionDescription.createBuilder()
                        .text(getDesc(name, descComponent))
                        .build());
    }

    public static <T> Option.Builder<T> getGenericOption(String name, String image) {
        return getGenericOption(name, image, null);
    }

    public static <T> Option.Builder<T> getGenericOption(String name, String image, DescComponent descComponent) {
        int[] dimensions = getImageDimensions(Utils.prefix(String.format("config/%s.png", image)));
        return Option.<T>createBuilder()
                .name(getOptionName(name))
                .description(OptionDescription.createBuilder()
                        .text(getDesc(name, descComponent))
                        .image(getImage(image), dimensions[0], dimensions[1])
                        .build());
    }

    public static int[] getImageDimensions(ResourceLocation location) {
        int[] cached = IMAGE_DIMENSIONS_CACHE.get(location);
        if (cached != null) {
            return cached;
        }

        Minecraft mc = Minecraft.getInstance();
        Optional<Resource> resource = mc.getResourceManager().getResource(location);
        if (resource.isPresent()) {
            try (InputStream inputStream = resource.get().open()) {
                int[] dimensions = readPngDimensions(inputStream);
                if (dimensions != null) {
                    IMAGE_DIMENSIONS_CACHE.put(location, dimensions);
                    return dimensions;
                }
            } catch (IOException ignored) {
                return new int[]{IMG_WIDTH, IMG_HEIGHT};
            }
        }
        return new int[]{IMG_WIDTH, IMG_HEIGHT};
    }

    /** Reads width and height directly from a PNG IHDR chunk without invoking AWT ImageIO. */
    static int[] readPngDimensions(InputStream inputStream) throws IOException {
        byte[] header = inputStream.readNBytes(24);
        if (header.length < 24) {
            return null;
        }
        for (int i = 0; i < PNG_SIGNATURE.length; i++) {
            if (header[i] != PNG_SIGNATURE[i]) {
                return null;
            }
        }
        int width = ((header[16] & 0xFF) << 24)
                | ((header[17] & 0xFF) << 16)
                | ((header[18] & 0xFF) << 8)
                | (header[19] & 0xFF);
        int height = ((header[20] & 0xFF) << 24)
                | ((header[21] & 0xFF) << 16)
                | ((header[22] & 0xFF) << 8)
                | (header[23] & 0xFF);
        return width > 0 && height > 0 ? new int[]{width, height} : null;
    }

    public static Component getCategoryName(String category) {
        return Component.translatable(
                String.format("yacl3.config.%s:config.category.%s", BetterClient.MOD_ID, category));
    }

    public static Component getGroupName(String category, String group) {
        return Component.translatable(
                String.format("yacl3.config.%s:config.category.%s.group.%s", BetterClient.MOD_ID, category, group));
    }

    private static Component getButtonOptionName(String option) {
        return Component.translatable(String.format("yacl3.config.%s:config.%s.button", BetterClient.MOD_ID, option));
    }

    private static Component getOptionName(String option) {
        return Component.translatable(String.format("yacl3.config.%s:config.%s", BetterClient.MOD_ID, option));
    }

    private static Component getDesc(String option, DescComponent descComponent) {
        MutableComponent component =
                Component.translatable(String.format("yacl3.config.%s:config.%s.desc", BetterClient.MOD_ID, option));
        if (descComponent != null) component.append(Component.literal("\n\n").append(descComponent.getText()));
        return component;
    }

    private static ResourceLocation getImage(String name) {
        return Utils.prefix(String.format("config/%s.png", name));
    }
}
