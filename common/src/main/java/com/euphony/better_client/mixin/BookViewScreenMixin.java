package com.euphony.better_client.mixin;

import com.euphony.better_client.service.BookScrollHelper;
import com.euphony.better_client.utils.mc.KeyUtils;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import static com.euphony.better_client.BetterClient.config;

@Mixin(BookViewScreen.class)
public abstract class BookViewScreenMixin extends Screen {
    @Shadow
    protected abstract void pageBack();

    @Shadow
    private int currentPage;

    @Shadow
    protected abstract int getNumPages();

    @Shadow
    protected abstract void pageForward();

    @Unique
    private double better_client$progress = 0;

    protected BookViewScreenMixin(Component component) {
        super(component);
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
