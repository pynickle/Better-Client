package com.euphony.better_client.mixin;

import com.euphony.better_client.service.BookScrollHelper;
import com.euphony.better_client.utils.mc.KeyUtils;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

import static com.euphony.better_client.BetterClient.config;

@Mixin(BookEditScreen.class)
public abstract class BookEditScreenMixin extends Screen {
    @Shadow
    @Final
    private List<String> pages;

    @Shadow
    protected abstract void pageBack();

    @Shadow
    protected abstract void pageForward();

    @Shadow
    private int currentPage;

    @Shadow
    protected abstract int getNumPages();

    @Unique
    private List<String> better_client$initialPages = List.of();

    @Unique
    private double better_client$progress = 0;

    protected BookEditScreenMixin(Component component) {
        super(component);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void better_client$captureInitialPages(CallbackInfo ci) {
        this.better_client$initialPages = BookScrollHelper.normalizePages(this.pages);
    }

    @Override
    public void onClose() {
        if (!config.enableBookSaveConfirmation) {
            super.onClose();
            return;
        }

        if (BookScrollHelper.hasUnsavedChanges(this.better_client$initialPages, this.pages)) {
            this.minecraft.gui.setScreen(new ConfirmScreen(
                    (response) -> {
                        if (response) {
                            this.minecraft.gui.setScreen(null);
                        } else {
                            this.minecraft.gui.setScreen(this);
                        }
                    },
                    Component.translatable("message.better_client.book_save.title"),
                    Component.translatable("message.better_client.book_save.question")));
        } else {
            super.onClose();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (!config.enableBookScroll) return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);

        BookScrollHelper.ScrollStep step = BookScrollHelper.accumulate(
                this.better_client$progress,
                horizontalAmount,
                verticalAmount,
                KeyUtils.hasControlDown(),
                config.ctrlSpeedMultiplier);
        this.better_client$progress = step.remainingProgress();

        boolean pageTurned = BookScrollHelper.applyPageTurns(
                step.pageDelta(),
                () -> this.currentPage,
                this::getNumPages,
                this::pageBack,
                this::pageForward);

        if (pageTurned && config.enablePageTurnSound) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
        return true;
    }
}
