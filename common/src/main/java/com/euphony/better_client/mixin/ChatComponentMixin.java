package com.euphony.better_client.mixin;

import com.euphony.better_client.config.Config;
import com.euphony.better_client.mixin.accessor.DelayedMessageDeletionAccessor;
import com.euphony.better_client.service.ChatHistoryManager;
import com.euphony.better_client.service.ChatMessageStackManager;
import com.euphony.better_client.service.HistoryBoundaryRenderer;
import com.euphony.better_client.service.MessageStacker;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.ListIterator;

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
    private boolean newMessageSinceScroll;

    @Shadow
    public abstract boolean isChatFocused();

    @Shadow
    private void refreshTrimmedMessages() {
    }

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
            return;
        }
        ChatMessageStackManager.clear();
    }

    @WrapOperation(
            method =
                    "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            at = @At(
                    value = "INVOKE",
                    target =
                            "Lnet/minecraft/client/gui/components/ChatComponent;addMessageToDisplayQueue(Lnet/minecraft/client/GuiMessage;)V"))
    private void better_client$stackIncomingMessage(
            ChatComponent instance, GuiMessage message, Operation<Void> original) {
        MessageStacker.MatchResult<GuiMessage, MessageSignature> match =
                ChatMessageStackManager.onIncomingMessage(message, this.allMessages);
        if (match == null) {
            original.call(instance, message);
            return;
        }

        int oldScrollPos = this.chatScrollbarPos;
        boolean preserveScroll = this.isChatFocused() && oldScrollPos > 0;
        int replacedIndex = better_client$indexOfIdentity(this.allMessages, match.replacedMessage());
        if (replacedIndex >= 0) {
            this.allMessages.remove(replacedIndex);
        }
        int removedBelowViewport = better_client$removeTrimmedLinesByMessageIndex(replacedIndex, oldScrollPos);

        if (preserveScroll) {
            this.chatScrollbarPos = 0;
        }
        original.call(instance, message);
        if (preserveScroll) {
            int addedLines = better_client$countLeadingEntryLines();
            this.chatScrollbarPos = MessageStacker.adjustScrollPos(
                    oldScrollPos, removedBelowViewport, addedLines, this.trimmedMessages.size(), this.getLinesPerPage());
            this.newMessageSinceScroll = this.chatScrollbarPos > 0;
        }
    }

    @WrapOperation(
            method = "addMessageToDisplayQueue(Lnet/minecraft/client/GuiMessage;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/GuiMessage;content()Lnet/minecraft/network/chat/Component;"))
    private Component better_client$displayContentWithStackCounter(
            GuiMessage message, Operation<Component> original) {
        Component baseContent = original.call(message);
        return ChatMessageStackManager.displayContent(message, baseContent);
    }

    @Inject(method = "addMessageToQueue(Lnet/minecraft/client/GuiMessage;)V", at = @At("TAIL"))
    private void better_client$pruneStackMetadata(GuiMessage message, CallbackInfo ci) {
        ChatMessageStackManager.pruneIfNeeded(this.allMessages);
    }

    @Inject(
            method = "deleteMessageOrDelay(Lnet/minecraft/network/chat/MessageSignature;)Lnet/minecraft/client/gui/components/ChatComponent$DelayedMessageDeletion;",
            at = @At("HEAD"),
            cancellable = true)
    private void better_client$handleStackedDeletion(
            MessageSignature signature, CallbackInfoReturnable<ChatComponent.DelayedMessageDeletion> cir) {
        if (signature == null) {
            return;
        }
        int time = this.minecraft.gui.getGuiTicks();
        ListIterator<GuiMessage> iterator = this.allMessages.listIterator();
        while (iterator.hasNext()) {
            GuiMessage message = iterator.next();
            if (!ChatMessageStackManager.containsSignature(message, signature)) {
                continue;
            }
            int deletableAfter = message.addedTime() + 60;
            if (time < deletableAfter) {
                cir.setReturnValue(DelayedMessageDeletionAccessor.better_client$create(signature, deletableAfter));
                return;
            }

            MessageStacker.DeletionResult<MessageSignature> result =
                    ChatMessageStackManager.handleSignatureDeletion(message, signature);
            if (result == null || result.deleteWholeEntry()) {
                return;
            }
            if (signature.equals(message.signature())) {
                GuiMessage replacement = new GuiMessage(
                        message.addedTime(),
                        message.content(),
                        result.replacementSignature(),
                        message.tag());
                iterator.set(replacement);
                ChatMessageStackManager.replaceHandle(message, replacement);
                ChatHistoryManager.replaceBoundaryHandle(message, replacement);
            }
            this.refreshTrimmedMessages();
            cir.setReturnValue(null);
            return;
        }
    }

    @Unique
    private static int better_client$indexOfIdentity(List<GuiMessage> list, GuiMessage target) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == target) {
                return i;
            }
        }
        return -1;
    }

    @Unique
    private int better_client$removeTrimmedLinesByMessageIndex(int targetMessageIndex, int oldScrollPos) {
        if (targetMessageIndex < 0) {
            return 0;
        }
        int seenEntries = -1;
        int startIndex = -1;
        for (int i = 0; i < this.trimmedMessages.size(); i++) {
            GuiMessage.Line line = this.trimmedMessages.get(i);
            if (line != null && line.endOfEntry()) {
                seenEntries++;
                if (seenEntries == targetMessageIndex) {
                    startIndex = i;
                    break;
                }
            }
        }
        if (startIndex < 0) {
            return 0;
        }

        int removedBelowViewport = 0;
        int originalIndex = startIndex;
        do {
            if (originalIndex < oldScrollPos) {
                removedBelowViewport++;
            }
            this.trimmedMessages.remove(startIndex);
            originalIndex++;
        } while (startIndex < this.trimmedMessages.size() && !this.trimmedMessages.get(startIndex).endOfEntry());
        return removedBelowViewport;
    }

    @Unique
    private int better_client$countLeadingEntryLines() {
        if (this.trimmedMessages.isEmpty()) {
            return 0;
        }
        int count = 1;
        while (count < this.trimmedMessages.size() && !this.trimmedMessages.get(count).endOfEntry()) {
            count++;
        }
        return count;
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
