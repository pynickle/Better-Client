package com.euphony.better_client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.euphony.better_client.BetterClient.config;

@Mixin(targets = "net.minecraft.client.gui.screens.inventory.MerchantScreen$TradeOfferButton")
public abstract class MerchantTradeOfferButtonMixin extends AbstractWidget {
    @Shadow
    @Final
    private MerchantOffer offer;

    protected MerchantTradeOfferButtonMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Inject(
            method = "extractButtonArrows(Lnet/minecraft/client/gui/GuiGraphicsExtractor;I)V",
            at = @At("TAIL"))
    private void better_client$injectExtractButtonArrows(
            GuiGraphicsExtractor graphics, int decorHeight, CallbackInfo ci) {
        if (config.enableDisplayRemainingSales) {
            int remainingUses = Math.max(0, this.offer.getMaxUses() - this.offer.getUses());

            graphics.pose().pushMatrix();

            graphics.pose().translate(this.getX() + 56, decorHeight + 11);
            graphics.pose().scale(0.6F, 0.6F);
            graphics.text(Minecraft.getInstance().font, String.valueOf(remainingUses), 0, 0, 0xFFFFFFFF, false);

            graphics.pose().popMatrix();
        }
    }
}
