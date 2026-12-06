package com.euphony.better_client.config.screen;

import com.euphony.better_client.config.screen.category.*;
import com.euphony.better_client.config.screen.widget.CategoryButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

public class YACLConfigScreen extends Screen {
    public static final String CLIENT_CATEGORY = "client";

    private final Screen parent;

    public YACLConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("yacl3.config.better_client:config"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        context.pose().pushMatrix();
        float scale = 2.0F;
        context.pose().translate((float) this.width / 2, 10);
        context.pose().scale(scale, scale);
        context.pose().translate((float) -this.width / 2, 0);
        context.centeredText(this.minecraft.font, this.title, this.width / 2, 0, 0xFFFFFFFF);
        context.pose().popMatrix();
    }

    @Override
    protected void init() {
        super.init();

        int spacing = 18;
        int startX = 20;
        int startY = 50;
        int buttonHeight = 20;
        int buttonWidth = Math.max(40, (this.width - startX * 2 - spacing * 3) / 4);
        int secondRowY = startY + buttonHeight + spacing;

        addCategory(startX, startY, buttonWidth, buttonHeight, "chat", Items.WRITABLE_BOOK, ChatConfigScreen::generateScreen);
        addCategory(startX + (buttonWidth + spacing), startY, buttonWidth, buttonHeight, "cheating", Items.BARRIER, CheatingConfigScreen::generateScreen);
        addCategory(startX + (buttonWidth + spacing) * 2, startY, buttonWidth, buttonHeight, "merchant", Items.EMERALD, MerchantConfigScreen::generateScreen);
        addCategory(startX + (buttonWidth + spacing) * 3, startY, buttonWidth, buttonHeight, "optimization", Items.BLAZE_POWDER, OptimizationConfigScreen::generateScreen);

        addCategory(startX, secondRowY, buttonWidth, buttonHeight, "screen", Items.ITEM_FRAME, ScreenConfigScreen::generateScreen);
        addCategory(startX + (buttonWidth + spacing), secondRowY, buttonWidth, buttonHeight, "tooltip", Items.BOOK, TooltipConfigScreen::generateScreen);
        addCategory(startX + (buttonWidth + spacing) * 2, secondRowY, buttonWidth, buttonHeight, "visuality", Items.ENDER_EYE, VisualityConfigScreen::generateScreen);
        addCategory(startX + (buttonWidth + spacing) * 3, secondRowY, buttonWidth, buttonHeight, "miscellaneities", Items.BUNDLE, MiscellaneitiesConfigScreen::generateScreen);

        int doneButtonWidth = Math.clamp(this.width - 300, Math.min(120, this.width - 40), 200);
        Button doneButton = Button.builder(CommonComponents.GUI_DONE, btn -> this.minecraft.gui.setScreen(this.parent))
                .bounds(this.width / 2 - doneButtonWidth / 2, this.height - 30, doneButtonWidth, 20)
                .build();

        this.addRenderableWidget(doneButton);
    }

    private void addCategory(
            int x, int y, int width, int height, String categoryKey, Item icon, Function<Screen, Screen> factory) {
        addRenderableWidget(new CategoryButton(
                x,
                y,
                width,
                height,
                Component.translatable("yacl3.config.better_client:config.category." + categoryKey),
                icon,
                btn -> this.minecraft.gui.setScreen(factory.apply(this))));
    }
}
