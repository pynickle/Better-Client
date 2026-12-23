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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.util.FormattedCharSequence;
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

import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;

import static com.euphony.better_client.BetterClient.config;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private List<GuiMessage> allMessages;

    @Shadow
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
    public int getLinesPerPage() {
        return 0;
    }

    @Shadow
    private int getLineHeight() {
        return 0;
    }

    @Shadow
    private int getWidth() {
        return 0;
    }

    @Shadow
    private double getScale() {
        return 0.0;
    }

    @Unique
    private HistoryBoundaryRenderer.Layout better_client$historyBoundaryLayout = HistoryBoundaryRenderer.NONE;

    @ModifyExpressionValue(
            method = {
                    "addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V",
                    "addMessageToQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V",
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
                    "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At(
                    value = "INVOKE",
                    target =
                            "Lnet/minecraft/client/gui/components/ChatComponent;addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V"))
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
        int removedBelowViewport = better_client$removeTrimmedLines(match.replacedMessage(), oldScrollPos);

        if (preserveScroll) {
            this.chatScrollbarPos = 0;
        }
        original.call(instance, message);
        if (preserveScroll) {
            int addedLines = 0;
            for (GuiMessage.Line line : this.trimmedMessages) {
                if (line.parent() == message) {
                    addedLines++;
                } else {
                    break;
                }
            }
            this.chatScrollbarPos = MessageStacker.adjustScrollPos(
                    oldScrollPos, removedBelowViewport, addedLines, this.trimmedMessages.size(), this.getLinesPerPage());
            this.newMessageSinceScroll = this.chatScrollbarPos > 0;
        }
    }

    @WrapOperation(
            method = "addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/chat/GuiMessage;splitLines(Lnet/minecraft/client/gui/Font;I)Ljava/util/List;"))
    private List<FormattedCharSequence> better_client$wrapWithStackCounter(
            GuiMessage message, Font font, int maxWidth, Operation<List<FormattedCharSequence>> original) {
        Component displayContent = ChatMessageStackManager.displayContent(message);
        if (displayContent == message.content()) {
            return original.call(message, font, maxWidth);
        }
        int effectiveMaxWidth = maxWidth;
        GuiMessageTag tag = message.tag();
        if (tag != null && tag.icon() != null) {
            effectiveMaxWidth -= tag.icon().width + 4 + 2;
        }
        return ComponentRenderUtils.wrapComponents(displayContent, effectiveMaxWidth, font);
    }

    @Inject(method = "addMessageToQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V", at = @At("TAIL"))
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
        int time = this.minecraft.gui.hud.getGuiTicks();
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
                        message.source(),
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
    private int better_client$removeTrimmedLines(GuiMessage target, int oldScrollPos) {
        int removedBelowViewport = 0;
        int originalIndex = 0;
        Iterator<GuiMessage.Line> iterator = this.trimmedMessages.iterator();
        while (iterator.hasNext()) {
            GuiMessage.Line line = iterator.next();
            if (line.parent() == target) {
                if (originalIndex < oldScrollPos) {
                    removedBelowViewport++;
                }
                iterator.remove();
            }
            originalIndex++;
        }
        return removedBelowViewport;
    }

    @Unique
    private int better_client$getOffset() {
        LocalPlayer player = minecraft.player;
        if (player == null || player.isCreative() || player.isSpectator()) return 0;

        int offset = player.getArmorValue() > 0 ? 10 : 0;
        if (player.getAbsorptionAmount() > 0) offset += 10;
        return offset;
    }

    @ModifyConstant(
            method =
                    "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
            constant = @Constant(intValue = 40))
    private int better_client$textBottomOffset(int constant) {
        return constant + better_client$getOffset();
    }

    @Inject(method = "forEachLine", at = @At("HEAD"))
    private void better_client$prepareHistoryBoundary(CallbackInfoReturnable<Integer> cir) {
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
            method = "forEachLine",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/ChatComponent$LineConsumer;accept(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;IF)V"))
    private void better_client$shiftHistoryBoundary(
            ChatComponent.LineConsumer consumer,
            GuiMessage.Line line,
            int lineIndex,
            float alpha,
            Operation<Void> original) {
        int shift = HistoryBoundaryRenderer.shiftFor(lineIndex, this.chatScrollbarPos, this.better_client$historyBoundaryLayout);
        int shifted = lineIndex + shift;
        if (shifted >= this.getLinesPerPage()) {
            return;
        }
        original.call(consumer, line, shifted, alpha);
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/ChatComponent;forEachLine(Lnet/minecraft/client/gui/components/ChatComponent$AlphaCalculator;Lnet/minecraft/client/gui/components/ChatComponent$LineConsumer;)I",
                    ordinal = 1,
                    shift = At.Shift.AFTER))
    private void better_client$drawHistoryBoundary(
            ChatComponent.ChatGraphicsAccess graphics,
            int screenHeight,
            int ticks,
            ChatComponent.DisplayMode displayMode,
            CallbackInfo ci) {
        HistoryBoundaryRenderer.draw(
                graphics,
                displayMode,
                screenHeight,
                ticks,
                this.better_client$getOffset(),
                this.getLineHeight(),
                this.getScale(),
                this.getWidth(),
                this.chatScrollbarPos,
                this.getLinesPerPage(),
                this.better_client$historyBoundaryLayout);
    }
}
