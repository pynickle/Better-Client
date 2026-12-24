package com.euphony.better_client.client.renderer;

import com.euphony.better_client.config.option.PotionBarPos;
import com.euphony.better_client.service.PotionBarCache;
import com.euphony.better_client.service.PotionBarCache.EffectAdapter;
import com.euphony.better_client.service.PotionBarCache.VisibleEntry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.MobEffectTextureManager;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.euphony.better_client.BetterClient.config;

public class PotionBarRenderer {
    private static final int ROW_WIDTH = 78;
    private static final int ROW_HEIGHT = 16;
    private static final int ROW_GAP = 2;
    private static final int ICON_SIZE = 9;
    private static final int BAR_WIDTH = 45;
    private static final int BAR_HEIGHT = 4;
    private static final int AMP_BADGE_WIDTH = 10;
    private static final int MARGIN = 6;

    private static final int BACKGROUND_COLOR = 0x8F101014;
    private static final int BORDER_COLOR = 0xAAFFFFFF;
    private static final int BAR_BACKGROUND_COLOR = 0x8F000000;
    private static final int[] AMP_COLORS = {
            0xFF7FC7FF, 0xFF73D98A, 0xFFE6CF63, 0xFFFFA44D, 0xFFFF6B7A
    };
    private static final String[] ROMAN_LEVELS = {
            "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"
    };
    private static final int FALLBACK_BENEFICIAL_COLOR = 0xFF62D88B;
    private static final int FALLBACK_HARMFUL_COLOR = 0xFFE35B64;
    private static final int AMBIENT_COLOR = 0xFF7DB9FF;

    private static final Map<Holder<MobEffect>, Integer> VANILLA_EFFECT_COLORS = new HashMap<>();
    private static final PotionBarCache<Holder<MobEffect>, MobEffectInstance, ResourceLocation, Holder<MobEffect>> CACHE =
            new PotionBarCache<>(new EffectAdapter<>() {
                @Override
                public boolean showIcon(MobEffectInstance effect) {
                    return effect.showIcon();
                }

                @Override
                public boolean isAmbient(MobEffectInstance effect) {
                    return effect.isAmbient();
                }

                @Override
                public boolean isInfiniteDuration(MobEffectInstance effect) {
                    return effect.isInfiniteDuration();
                }

                @Override
                public int duration(MobEffectInstance effect) {
                    return effect.getDuration();
                }

                @Override
                public int amplifier(MobEffectInstance effect) {
                    return effect.getAmplifier();
                }

                @Override
                public ResourceLocation id(Holder<MobEffect> key, MobEffectInstance effect) {
                    return better_client$getEffectId(effect);
                }

                @Override
                public String namespace(ResourceLocation id) {
                    return id.getNamespace();
                }

                @Override
                public String path(ResourceLocation id) {
                    return id.getPath();
                }

                @Override
                public Holder<MobEffect> sprite(Holder<MobEffect> key, MobEffectInstance effect) {
                    return effect.getEffect();
                }

                @Override
                public int barColor(Holder<MobEffect> key, MobEffectInstance effect) {
                    return better_client$getBarColor(effect);
                }
            });

    static {
        VANILLA_EFFECT_COLORS.put(MobEffects.ABSORPTION, 0xFFE8C653);
        VANILLA_EFFECT_COLORS.put(MobEffects.BAD_OMEN, 0xFF6B516F);
        VANILLA_EFFECT_COLORS.put(MobEffects.BLINDNESS, 0xFF4A4A54);
        VANILLA_EFFECT_COLORS.put(MobEffects.CONDUIT_POWER, 0xFF4DB8D7);
        VANILLA_EFFECT_COLORS.put(MobEffects.DARKNESS, 0xFF3A3347);
        VANILLA_EFFECT_COLORS.put(MobEffects.DOLPHINS_GRACE, 0xFF58BFE5);
        VANILLA_EFFECT_COLORS.put(MobEffects.FIRE_RESISTANCE, 0xFFE98143);
        VANILLA_EFFECT_COLORS.put(MobEffects.GLOWING, 0xFFE0D46B);
        VANILLA_EFFECT_COLORS.put(MobEffects.DIG_SPEED, 0xFFE4C957);
        VANILLA_EFFECT_COLORS.put(MobEffects.HEALTH_BOOST, 0xFFE86473);
        VANILLA_EFFECT_COLORS.put(MobEffects.HERO_OF_THE_VILLAGE, 0xFF65D06C);
        VANILLA_EFFECT_COLORS.put(MobEffects.HUNGER, 0xFF9A6D35);
        VANILLA_EFFECT_COLORS.put(MobEffects.INFESTED, 0xFF7B6F61);
        VANILLA_EFFECT_COLORS.put(MobEffects.HARM, 0xFFD04650);
        VANILLA_EFFECT_COLORS.put(MobEffects.HEAL, 0xFFEF6F86);
        VANILLA_EFFECT_COLORS.put(MobEffects.INVISIBILITY, 0xFF8BA3B4);
        VANILLA_EFFECT_COLORS.put(MobEffects.JUMP, 0xFF74D46F);
        VANILLA_EFFECT_COLORS.put(MobEffects.LEVITATION, 0xFFB58EE6);
        VANILLA_EFFECT_COLORS.put(MobEffects.LUCK, 0xFF54C77D);
        VANILLA_EFFECT_COLORS.put(MobEffects.DIG_SLOWDOWN, 0xFF657086);
        VANILLA_EFFECT_COLORS.put(MobEffects.CONFUSION, 0xFF8F6AB6);
        VANILLA_EFFECT_COLORS.put(MobEffects.NIGHT_VISION, 0xFF5EA8E8);
        VANILLA_EFFECT_COLORS.put(MobEffects.OOZING, 0xFF82B456);
        VANILLA_EFFECT_COLORS.put(MobEffects.POISON, 0xFF7EC655);
        VANILLA_EFFECT_COLORS.put(MobEffects.RAID_OMEN, 0xFF8D5576);
        VANILLA_EFFECT_COLORS.put(MobEffects.REGENERATION, 0xFFEF7BC6);
        VANILLA_EFFECT_COLORS.put(MobEffects.DAMAGE_RESISTANCE, 0xFFB88962);
        VANILLA_EFFECT_COLORS.put(MobEffects.SATURATION, 0xFFF08D4B);
        VANILLA_EFFECT_COLORS.put(MobEffects.SLOW_FALLING, 0xFFC2DDF1);
        VANILLA_EFFECT_COLORS.put(MobEffects.MOVEMENT_SLOWDOWN, 0xFF6F9CC8);
        VANILLA_EFFECT_COLORS.put(MobEffects.MOVEMENT_SPEED, 0xFF62D8A6);
        VANILLA_EFFECT_COLORS.put(MobEffects.DAMAGE_BOOST, 0xFFD7594D);
        VANILLA_EFFECT_COLORS.put(MobEffects.TRIAL_OMEN, 0xFF5D7DB8);
        VANILLA_EFFECT_COLORS.put(MobEffects.UNLUCK, 0xFF6F8A7B);
        VANILLA_EFFECT_COLORS.put(MobEffects.WATER_BREATHING, 0xFF4FA8E2);
        VANILLA_EFFECT_COLORS.put(MobEffects.WEAKNESS, 0xFF8A8E9D);
        VANILLA_EFFECT_COLORS.put(MobEffects.WEAVING, 0xFFC7C0A7);
        VANILLA_EFFECT_COLORS.put(MobEffects.WIND_CHARGED, 0xFF88DDE7);
        VANILLA_EFFECT_COLORS.put(MobEffects.WITHER, 0xFF58505B);
    }

    private PotionBarRenderer() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        if (!config.enablePotionBar) return;

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui) return;
        if (minecraft.screen instanceof EffectRenderingInventoryScreen<?>) return;

        boolean hideAmbientHud = config.isHideAmbientEffectsEnabled() && config.hideAmbientEffectHud;
        List<VisibleEntry<Holder<MobEffect>, MobEffectInstance, ResourceLocation, Holder<MobEffect>>> visibleEffects =
                CACHE.getVisibleEntries(
                        minecraft.level,
                        player,
                        player.getUUID(),
                        player.getActiveEffectsMap(),
                        hideAmbientHud,
                        config.potionBarMaxEffects);
        if (visibleEffects.isEmpty()) {
            return;
        }

        int hudHeight = visibleEffects.size() * ROW_HEIGHT + (visibleEffects.size() - 1) * ROW_GAP;
        int x = better_client$getX(minecraft, ROW_WIDTH);
        int y = better_client$getY(minecraft, hudHeight);
        MobEffectTextureManager mobEffectTextures = minecraft.getMobEffectTextures();

        for (int i = 0; i < visibleEffects.size(); i++) {
            better_client$drawRow(graphics, mobEffectTextures, visibleEffects.get(i), x, y);
            y += ROW_HEIGHT + ROW_GAP;
        }
    }

    public static boolean shouldHideVanillaEffectHud() {
        return config.enablePotionBar && !config.showVanillaEffectHud;
    }

    public static void reset() {
        CACHE.reset();
    }

    private static int better_client$getX(Minecraft minecraft, int hudWidth) {
        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int x = switch (config.potionBarPos) {
            case TOP_LEFT, BOTTOM_LEFT -> MARGIN;
            case TOP_RIGHT, BOTTOM_RIGHT -> screenWidth - hudWidth - MARGIN;
            case CENTER -> (screenWidth - hudWidth) / 2;
            case CUSTOM -> config.potionBarXOffset;
        };
        if (config.potionBarPos != PotionBarPos.CUSTOM) {
            x += config.potionBarXOffset;
        }
        return Mth.clamp(x, 0, Math.max(0, screenWidth - hudWidth));
    }

    private static int better_client$getY(Minecraft minecraft, int hudHeight) {
        int screenHeight = minecraft.getWindow().getGuiScaledHeight();
        int y = switch (config.potionBarPos) {
            case BOTTOM_LEFT, BOTTOM_RIGHT -> screenHeight - hudHeight - MARGIN;
            case TOP_LEFT, TOP_RIGHT, CENTER -> MARGIN;
            case CUSTOM -> config.getPotionBarYOffset();
        };
        if (config.potionBarPos != PotionBarPos.CUSTOM) {
            y += config.getPotionBarYOffset();
        }
        return Mth.clamp(y, 0, Math.max(0, screenHeight - hudHeight));
    }

    private static void better_client$drawRow(
            GuiGraphics graphics,
            MobEffectTextureManager mobEffectTextures,
            VisibleEntry<Holder<MobEffect>, MobEffectInstance, ResourceLocation, Holder<MobEffect>> entry,
            int x,
            int y) {
        graphics.fill(x, y, x + ROW_WIDTH, y + ROW_HEIGHT, BACKGROUND_COLOR);
        graphics.renderOutline(x, y, ROW_WIDTH, ROW_HEIGHT, BORDER_COLOR);
        TextureAtlasSprite sprite = mobEffectTextures.get(entry.sprite());
        graphics.blit(x + 3, y + 3, 0, ICON_SIZE, ICON_SIZE, sprite);

        better_client$drawAmplifierBadge(graphics, entry.amplifier(), x + 16, y);

        int barX = x + 29;
        int barY = y + 6;
        graphics.fill(barX, barY, barX + BAR_WIDTH, barY + BAR_HEIGHT, BAR_BACKGROUND_COLOR);
        int fillWidth = Math.round(BAR_WIDTH * entry.progress(entry.effect().getDuration()));
        if (fillWidth > 0) {
            graphics.fill(barX, barY, barX + fillWidth, barY + BAR_HEIGHT, entry.barColor());
        }
        graphics.renderOutline(barX, barY, BAR_WIDTH, BAR_HEIGHT, 0x99FFFFFF);
    }

    private static void better_client$drawAmplifierBadge(GuiGraphics graphics, int amplifier, int x, int rowY) {
        int level = amplifier + 1;
        if (level > 5) {
            better_client$drawRomanAmplifier(graphics, level, x, rowY);
            return;
        }

        int y = rowY + 4;
        for (int i = 0; i < level; i++) {
            int cellX = x + i * 2;
            int height = 2 + i;
            int color = AMP_COLORS[Math.min(i, AMP_COLORS.length - 1)];
            graphics.fill(cellX, y + 6 - height, cellX + 1, y + 6, color);
        }
    }

    private static void better_client$drawRomanAmplifier(GuiGraphics graphics, int level, int x, int y) {
        Font font = Minecraft.getInstance().font;
        String text = level <= ROMAN_LEVELS.length ? ROMAN_LEVELS[level - 1] : "X+";
        int textWidth = font.width(text);
        float scale = Math.min(0.65F, (float) AMP_BADGE_WIDTH / Math.max(1, textWidth));
        float centeredX = x + (AMP_BADGE_WIDTH - textWidth * scale) / 2.0F;
        float centeredY = y + (ROW_HEIGHT - font.lineHeight * scale) / 2.0F;

        graphics.pose().pushPose();
        graphics.pose().translate(centeredX, centeredY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, AMP_COLORS[AMP_COLORS.length - 1], false);
        graphics.pose().popPose();
    }

    private static int better_client$getBarColor(MobEffectInstance effect) {
        if (effect.isAmbient() || effect.isInfiniteDuration()) return AMBIENT_COLOR;

        Integer color = VANILLA_EFFECT_COLORS.get(effect.getEffect());
        if (color != null) return color;

        return effect.getEffect().value().isBeneficial() ? FALLBACK_BENEFICIAL_COLOR : FALLBACK_HARMFUL_COLOR;
    }

    private static ResourceLocation better_client$getEffectId(MobEffectInstance effect) {
        return effect.getEffect()
                .unwrapKey()
                .map(ResourceKey::location)
                .orElseGet(() -> {
                    ResourceLocation key = BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
                    return key != null ? key : ResourceLocation.withDefaultNamespace("unknown");
                });
    }
}
