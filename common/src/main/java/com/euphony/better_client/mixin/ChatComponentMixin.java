package com.euphony.better_client.mixin;

import com.euphony.better_client.config.Config;
import com.euphony.better_client.service.ChatHistoryManager;
import com.euphony.better_client.service.HistoryBoundaryRenderer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

import static com.euphony.better_client.BetterClient.config;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private List<GuiMessage> allMessages;

    @Shadow
    @Final
    private List<GuiMessage.Line> trimmedMessages;

    @Shadow
    private int chatScrollbarPos;

    @Shadow
    public abstract int getLinesPerPage();

    @Shadow
    private int getLineHeight() {
        return 0;
    }

    @Shadow
    public abstract int getWidth();

    @Shadow
    public abstract double getScale();

    @Shadow
    private boolean isChatHidden() {
        return false;
    }

    @Unique
    private HistoryBoundaryRenderer.Layout better_client$historyBoundaryLayout = HistoryBoundaryRenderer.NONE;

    @Unique
    private int better_client$currentLineShift = 0;

    @ModifyExpressionValue(
            method = {
                    "addMessageToDisplayQueue(Lnet/minecraft/client/GuiMessage;)V",
                    "addMessageToQueue(Lnet/minecraft/client/GuiMessage;)V",
                    "addRecentChat(Ljava/lang/String;)V"
            },
            at = @At(value = "CONSTANT", args = "intValue=100"))
    private int better_client$moreMessages(int chatMaxMessages) {
        if (config.enableLongerChatHistory) {
            return Config.clampChatMaxMessages(config.chatMaxMessages);
        }
        return chatMaxMessages;
    }

    @Inject(
            at = {@At("HEAD")},
            method = {"clearMessages(Z)V"},
            cancellable = true)
    private void better_client$clear(boolean history, CallbackInfo ci) {
        if (ChatHistoryManager.shouldCancelVanillaClear(history)) {
            ci.cancel();
        }
    }

    @Unique
    private int better_client$getOffset() {
        LocalPlayer player = minecraft.player;
        if (player == null || player.isCreative() || player.isSpectator()) return 0;

        int offset = player.getArmorValue() > 0 ? 10 : 0;
        if (player.getAbsorptionAmount() > 0) offset += 10;
        return offset;
    }

    @ModifyConstant(method = "render", constant = @Constant(intValue = 40))
    private int better_client$textBottomOffset(int constant) {
        return constant + better_client$getOffset();
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void better_client$prepareHistoryBoundary(
            GuiGraphics guiGraphics, int tickCount, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        this.better_client$currentLineShift = 0;
        this.better_client$historyBoundaryLayout = HistoryBoundaryRenderer.layout(
                this.minecraft,
                this.allMessages,
                this.trimmedMessages,
                this.chatScrollbarPos,
                this.getLinesPerPage(),
                this.getWidth(),
                this.getScale());
    }

    @WrapOperation(
            method = "render",
            at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;"))
    private Object better_client$shiftHistoryBoundaryLine(List<?> list, int index, Operation<Object> original) {
        this.better_client$currentLineShift = 0;
        if (list == this.trimmedMessages && this.better_client$historyBoundaryLayout.shift() > 0) {
            int lineIndex = index - this.chatScrollbarPos;
            int shift = HistoryBoundaryRenderer.shiftFor(
                    lineIndex, this.chatScrollbarPos, this.better_client$historyBoundaryLayout);
            if (lineIndex + shift >= this.getLinesPerPage()) {
                return null;
            }
            this.better_client$currentLineShift = shift;
        }
        return original.call(list, index);
    }

    @Inject(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V", ordinal = 0))
    private void better_client$pushLineShift(
            GuiGraphics guiGraphics, int tickCount, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        if (this.better_client$currentLineShift > 0) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0F, -this.better_client$currentLineShift * this.getLineHeight(), 0.0F);
        }
    }

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V",
                    ordinal = 0,
                    shift = At.Shift.AFTER))
    private void better_client$popLineShift(
            GuiGraphics guiGraphics, int tickCount, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        if (this.better_client$currentLineShift > 0) {
            guiGraphics.pose().popPose();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void better_client$drawHistoryBoundary(
            GuiGraphics guiGraphics, int tickCount, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        if (this.isChatHidden() || this.trimmedMessages.isEmpty()) {
            return;
        }
        HistoryBoundaryRenderer.draw(
                guiGraphics,
                focused,
                tickCount,
                this.better_client$getOffset(),
                this.getLineHeight(),
                this.getScale(),
                this.getWidth(),
                this.chatScrollbarPos,
                this.getLinesPerPage(),
                this.better_client$historyBoundaryLayout);
    }
}
