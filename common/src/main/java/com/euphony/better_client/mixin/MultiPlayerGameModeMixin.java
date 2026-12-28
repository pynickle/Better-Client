package com.euphony.better_client.mixin;

import com.euphony.better_client.client.events.TradingHudEvent;
import com.euphony.better_client.utils.data.MerchantInfo;
import com.euphony.better_client.utils.mc.TradingUtils;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static com.euphony.better_client.BetterClient.config;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Unique
    private boolean better_client$merchantBlockOpensTrade;

    // Evaluated before the block mutates. Item use and placement never call these block methods,
    // so a sneak-place against a trader does not take a slot in the merchant queue.
    @Inject(method = "performUseItemOn", at = @At("HEAD"))
    private void better_client$prepareMerchantBlockUse(
            LocalPlayer player, InteractionHand hand, BlockHitResult hitResult, CallbackInfoReturnable<InteractionResult> cir) {
        this.better_client$merchantBlockOpensTrade = TradingHudEvent.blockUseOpensMerchant(player, hand, hitResult.getBlockPos());
    }

    @WrapOperation(
            method = "performUseItemOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;"))
    private ItemInteractionResult better_client$captureBlockItemUse(
            BlockState state,
            ItemStack stack,
            Level level,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult,
            Operation<ItemInteractionResult> original) {
        ItemInteractionResult result = original.call(state, stack, level, player, hand, hitResult);
        if (result.consumesAction()) {
            better_client$recordMerchantBlockUse(InteractionResult.SUCCESS);
        }
        return result;
    }

    @WrapOperation(
            method = "performUseItemOn",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/block/state/BlockState;useWithoutItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult better_client$captureBlockUse(
            BlockState state,
            Level level,
            Player player,
            BlockHitResult hitResult,
            Operation<InteractionResult> original) {
        InteractionResult result = original.call(state, level, player, hitResult);
        better_client$recordMerchantBlockUse(result);
        return result;
    }

    @Unique
    private void better_client$recordMerchantBlockUse(InteractionResult result) {
        if (!this.better_client$merchantBlockOpensTrade || !result.consumesAction()) {
            return;
        }

        this.better_client$merchantBlockOpensTrade = false;
        TradingHudEvent.markPlayerMerchantInteraction();
    }

    // Runs before vanilla sends ServerboundInteractPacket, and before the end-of-tick HUD request.
    @Inject(method = "interactAt", at = @At("HEAD"))
    private void better_client$onInteractWithEntity(
            Player player,
            Entity entity,
            EntityHitResult hitResult,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (!config.enableTradingHud || !TradingUtils.expectsMerchantScreenOnPlayerInteract(entity, player, hand)) {
            return;
        }

        MerchantInfo merchantInfo = MerchantInfo.getInstance();
        merchantInfo.getLastEntityId().ifPresent(lastEntityId -> {
            if (entity.getId() == lastEntityId && !merchantInfo.getOffers().isEmpty()) {
                TradingHudEvent.setWindowOpen(true);
            }
        });
        TradingHudEvent.markPlayerMerchantInteraction();
    }
}
