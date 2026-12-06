package com.euphony.better_client.mixin;

import com.euphony.better_client.screen.widget.FastTradingButton;
import com.euphony.better_client.utils.mc.ItemUtils;
import com.euphony.better_client.utils.mc.KeyUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.euphony.better_client.BetterClient.config;

@Mixin(MerchantScreen.class)
public abstract class MerchantScreenMixin extends AbstractContainerScreen<MerchantMenu> {
    @Shadow
    private int shopItem;

    @Unique
    private int better_client$tradeState = 0;

    @Unique
    private FastTradingButton better_client$fastTradingButton;

    @Unique
    private int better_client$lastCachedShopItem = -1;

    @Unique
    private boolean better_client$lastCachedInactiveAlt;

    @Unique
    private MerchantOffer better_client$lastCachedOffer;

    @Inject(method = "init", at = @At("TAIL"))
    private void better_client$addSpeedTradeButton(CallbackInfo ci) {
        if (!config.enableFastTrading) return;

        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;

        this.better_client$fastTradingButton = new FastTradingButton(i + 247, j + 37, 18, 18, (button) -> {
            if (this.minecraft.getConnection() == null) return;
            this.menu.setSelectionHint(this.shopItem);
            this.minecraft.getConnection().send(new ServerboundSelectTradePacket(this.shopItem));
            better_client$tradeState = 1;
        });
        this.better_client$lastCachedShopItem = -1;
        this.better_client$lastCachedOffer = null;
        this.addRenderableWidget(better_client$fastTradingButton);
    }

    @Override
    protected void containerTick() {
        super.containerTick();

        if (!config.enableFastTrading || this.better_client$fastTradingButton == null) return;

        this.better_client$fastTradingButton.active = false;

        if (this.minecraft.player == null) return;

        MerchantOffers offers = this.menu.getOffers();
        if (this.shopItem < 0 || this.shopItem >= offers.size()) {
            this.better_client$tradeState = 0;
            return;
        }

        Inventory inventory = this.minecraft.player.getInventory();
        MerchantOffer merchantOffer = offers.get(this.shopItem);
        ItemStack sellItem = merchantOffer.getResult();
        boolean inactiveAlt = better_client$isInactiveAlt(sellItem);

        if (!merchantOffer.isOutOfStock() && !inactiveAlt) {
            ItemStack costA = merchantOffer.getCostA();
            ItemStack costB = merchantOffer.getCostB();

            ItemStack slotA = menu.slots.get(0).getItem();
            ItemStack slotB = menu.slots.get(1).getItem();

            int costACount = better_client$getItemTotalCountWithSlots(inventory, costA, slotA, slotB);
            boolean hasEnoughCostA = costA.getCount() > 0 && costACount >= costA.getCount();

            if (!costB.isEmpty()) {
                int costBCount = better_client$getItemTotalCountWithSlots(inventory, costB, slotA, slotB);
                boolean hasEnoughCostB = costB.getCount() > 0 && costBCount >= costB.getCount();
                this.better_client$fastTradingButton.active = hasEnoughCostA && hasEnoughCostB;
            } else {
                this.better_client$fastTradingButton.active = hasEnoughCostA;
            }
        }

        if (this.better_client$lastCachedShopItem != this.shopItem
                || this.better_client$lastCachedInactiveAlt != inactiveAlt
                || this.better_client$lastCachedOffer != merchantOffer) {
            Component tradeDescription = better_client$generateTradeDescription(merchantOffer, inactiveAlt);
            this.better_client$fastTradingButton.setTooltip(Tooltip.create(tradeDescription));
            this.better_client$lastCachedShopItem = this.shopItem;
            this.better_client$lastCachedInactiveAlt = inactiveAlt;
            this.better_client$lastCachedOffer = merchantOffer;
        }

        if (better_client$tradeState > 0) {
            switch (better_client$tradeState) {
                case 1 -> {
                    ItemStack costA = merchantOffer.getCostA();
                    if (!costA.isEmpty()) {
                        better_client$fillSlot(0, costA);
                    }
                    ItemStack costB = merchantOffer.getCostB();
                    if (!costB.isEmpty()) {
                        better_client$fillSlot(1, costB);
                    }
                    better_client$tradeState = 2;
                }
                case 2 -> {
                    if (!this.menu.getSlot(2).getItem().isEmpty()) {
                        slotClicked(this.menu.getSlot(2), 2, 0, ContainerInput.QUICK_MOVE);
                        better_client$tradeState = 3;
                    } else {
                        better_client$tradeState = 4;
                    }
                }
                case 3 -> {
                    if (!merchantOffer.isOutOfStock() && inventory.getFreeSlot() != -1) {
                        better_client$tradeState = 1;
                    } else {
                        better_client$tradeState = 4;
                    }
                }
                case 4 -> {
                    if (!this.menu.getSlot(0).getItem().isEmpty()) {
                        slotClicked(this.menu.getSlot(0), 0, 0, ContainerInput.QUICK_MOVE);
                    }
                    if (!this.menu.getSlot(1).getItem().isEmpty()) {
                        slotClicked(this.menu.getSlot(1), 1, 0, ContainerInput.QUICK_MOVE);
                    }
                    better_client$tradeState = 0;
                }
                default -> better_client$tradeState = 0;
            }
        }
    }

    @Unique
    private void better_client$fillSlot(int targetSlotIndex, ItemStack requiredItem) {
        int maxStackSize = requiredItem.getMaxStackSize();
        ItemStack existing = this.menu.getSlot(targetSlotIndex).getItem();
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameComponents(requiredItem, existing)) {
                slotClicked(this.menu.getSlot(targetSlotIndex), targetSlotIndex, 0, ContainerInput.QUICK_MOVE);
                if (!this.menu.getSlot(targetSlotIndex).getItem().isEmpty()) {
                    return;
                }
            } else if (existing.getCount() >= maxStackSize) {
                return;
            }
        }

        for (int i = 3; i < 39 && i < this.menu.slots.size(); i++) {
            ItemStack invStack = this.menu.getSlot(i).getItem();
            if (invStack.isEmpty() || !ItemStack.isSameItemSameComponents(requiredItem, invStack)) {
                continue;
            }

            slotClicked(this.menu.getSlot(i), i, 0, ContainerInput.PICKUP);
            slotClicked(this.menu.getSlot(targetSlotIndex), targetSlotIndex, 0, ContainerInput.PICKUP);

            if (!this.menu.getCarried().isEmpty()) {
                slotClicked(this.menu.getSlot(i), i, 0, ContainerInput.PICKUP);
                break;
            }
            if (this.menu.getSlot(targetSlotIndex).getItem().getCount() >= maxStackSize) {
                break;
            }
        }
    }

    @Unique
    private Component better_client$generateTradeDescription(MerchantOffer offer, boolean inactiveAlt) {
        ItemStack costA = offer.getCostA();
        ItemStack costB = offer.getCostB();
        ItemStack sellItem = offer.getResult();

        MutableComponent component = Component.empty();

        if (inactiveAlt) {
            component.append(Component.translatable("message.better_client.fast_trading.alt")
                    .withStyle(ChatFormatting.RED));
        }

        component.append(ItemUtils.getWrappedItemName(costA));
        if (!costB.isEmpty()) {
            component.append(Component.literal(" + ").withStyle(ChatFormatting.GRAY));
            component.append(ItemUtils.getWrappedItemName(costB));
        }

        component.append(Component.literal(" -> ").withStyle(ChatFormatting.GRAY));
        component.append(ItemUtils.getWrappedItemName(sellItem));

        return component;
    }

    @Unique
    private int better_client$getItemTotalCountWithSlots(Inventory inventory, ItemStack itemStack, ItemStack... slots) {
        int count = ItemUtils.getItemTotalCount(inventory, itemStack);
        for (ItemStack slot : slots) {
            if (slot != null && !slot.isEmpty() && ItemStack.isSameItemSameComponents(itemStack, slot)) {
                count += slot.getCount();
            }
        }
        return count;
    }

    @Unique
    private boolean better_client$isInactiveAlt(ItemStack sellItem) {
        return config.enableAltKey
                && !KeyUtils.hasAltDown()
                && (sellItem.isDamageableItem() || !sellItem.isStackable());
    }

    public MerchantScreenMixin(MerchantMenu abstractContainerMenu, Inventory inventory, Component component) {
        super(abstractContainerMenu, inventory, component);
    }

    @Inject(
            method =
                    "extractButtonArrows(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/item/trading/MerchantOffer;II)V",
            at = @At("TAIL"))
    private void better_client$injectExtractButtonArrows(
            GuiGraphicsExtractor graphics, MerchantOffer offer, int xo, int decorHeight, CallbackInfo ci) {
        if (config.enableDisplayRemainingSales) {
            int remainingUses = Math.max(0, offer.getMaxUses() - offer.getUses());

            graphics.pose().pushMatrix();

            graphics.pose().translate(xo + 61, decorHeight + 11);
            graphics.pose().scale(0.6F, 0.6F);
            graphics.text(this.font, String.valueOf(remainingUses), 0, 0, 0xFFFFFFFF, false);

            graphics.pose().popMatrix();
        }
    }
}
