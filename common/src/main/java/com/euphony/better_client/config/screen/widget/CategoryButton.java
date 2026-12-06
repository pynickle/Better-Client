package com.euphony.better_client.config.screen.widget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.NotNull;

public class CategoryButton extends Button {
    private static final int MARGIN = 8;
    private static final WidgetSprites SPRITES = new WidgetSprites(
            ResourceLocation.withDefaultNamespace("widget/button"),
            ResourceLocation.withDefaultNamespace("widget/button_disabled"),
            ResourceLocation.withDefaultNamespace("widget/button_highlighted"));

    private final ResourceLocation iconTexture;
    private final Component text;

    public CategoryButton(int x, int y, int w, int h, Component text, Item icon, OnPress onClick) {
        super(x, y, w, h, text, onClick, DEFAULT_NARRATION);
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(icon);
        this.iconTexture = ResourceLocation.fromNamespaceAndPath(
                itemId.getNamespace(), "textures/item/" + itemId.getPath() + ".png");
        this.text = text;
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        guiGraphics.blitSprite(
                SPRITES.get(this.active, this.isHoveredOrFocused()),
                this.getX(),
                this.getY(),
                this.getWidth(),
                this.getHeight());

        Minecraft mc = Minecraft.getInstance();
        guiGraphics.blit(
                this.iconTexture,
                this.getX() + 5,
                this.getY() + 2,
                0f,
                0f,
                16,
                16,
                16,
                16);

        guiGraphics.drawCenteredString(
                mc.font, text, getX() + width / 2 + MARGIN, getY() + (height - 8) / 2, 0xffffffff);
    }
}
