package com.euphony.better_client.mixin;

import com.euphony.better_client.screen.widget.FastTradingButton;
import com.euphony.better_client.utils.mc.ItemUtils;
import com.euphony.better_client.utils.mc.KeyUtils;
import com.euphony.better_client.utils.mc.ScreenUtils;
import net.minecraft.ChatFormatting;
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
    private int selectedOfferIndex;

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

    @Override
    protected void init() {
        super.init();
        if (!config.enableFastTrading) return;

        this.better_client$fastTradingButton = new FastTradingButton(
                this.leftPos + 247, this.topPos + 37, 18, 18, (button) -> {
            if (this.minecraft.getConnection() == null) return;
            this.menu.setSelectionHint(this.selectedOfferIndex);
            this.minecraft.getConnection().send(new ServerboundSelectTradePacket(this.selectedOfferIndex));
            better_client$tradeState = 1;
        });
        this.better_client$lastCachedShopItem = -1;
        this.better_client$lastCachedOffer = null;
        this.addRenderableWidget(better_client$fastTradingButton);
    }

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void better_client$repositionSpeedTradeButton(CallbackInfo ci) {
        if (this.better_client$fastTradingButton != null) {
            this.better_client$fastTradingButton.setPosition(this.leftPos + 247, this.topPos + 37);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();

        if (!config.enableFastTrading || this.better_client$fastTradingButton == null) return;

        this.better_client$fastTradingButton.active = false;

        if (this.minecraft.player == null) return;

        MerchantOffers offers = this.menu.getOffers();
        if (this.selectedOfferIndex < 0 || this.selectedOfferIndex >= offers.size()) {
            this.better_client$tradeState = 0;
            return;
        }

        Inventory inventory = this.minecraft.player.getInventory();
        MerchantOffer merchantOffer = offers.get(this.selectedOfferIndex);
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

        if (this.better_client$lastCachedShopItem != this.selectedOfferIndex
                || this.better_client$lastCachedInactiveAlt != inactiveAlt
                || this.better_client$lastCachedOffer != merchantOffer) {
            Component tradeDescription = better_client$generateTradeDescription(merchantOffer, inactiveAlt);
            this.better_client$fastTradingButton.setTooltip(Tooltip.create(tradeDescription));
            this.better_client$lastCachedShopItem = this.selectedOfferIndex;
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
                        better_client$clickSlot(2, ContainerInput.QUICK_MOVE);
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
                        better_client$clickSlot(0, ContainerInput.QUICK_MOVE);
                    }
                    if (!this.menu.getSlot(1).getItem().isEmpty()) {
                        better_client$clickSlot(1, ContainerInput.QUICK_MOVE);
                    }
                    better_client$tradeState = 0;
                }
                default -> better_client$tradeState = 0;
            }
        }
    }

    @Unique
    private void better_client$clickSlot(int slotIndex, ContainerInput containerInput) {
        ScreenUtils.clickSlot(this, slotIndex, 0, containerInput);
    }

    @Unique
    private void better_client$fillSlot(int targetSlotIndex, ItemStack requiredItem) {
        int maxStackSize = requiredItem.getMaxStackSize();
        ItemStack existing = this.menu.getSlot(targetSlotIndex).getItem();
        if (!existing.isEmpty()) {
            if (!ItemStack.isSameItemSameComponents(requiredItem, existing)) {
                better_client$clickSlot(targetSlotIndex, ContainerInput.QUICK_MOVE);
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

            better_client$clickSlot(i, ContainerInput.PICKUP);
            better_client$clickSlot(targetSlotIndex, ContainerInput.PICKUP);

            if (!this.menu.getCarried().isEmpty()) {
                better_client$clickSlot(i, ContainerInput.PICKUP);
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
}
