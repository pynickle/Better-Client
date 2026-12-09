package com.euphony.better_client.service;

import net.minecraft.client.Minecraft;
import net.minecraft.client.tutorial.TutorialSteps;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Dismisses the vanilla tutorial at most once per launch, only after client loading has finished
 * and only when the current step is not already {@link TutorialSteps#NONE}.
 *
 * <p>{@code Tutorial.setStep} unconditionally calls {@code Options.save()}. Waiting for game load
 * completion and avoiding redundant saves prevents overwriting {@code options.txt} before modded
 * key mappings have been loaded.
 */
public final class TutorialSkip {
    private boolean handled;

    public void trySkip(Minecraft minecraft) {
        if (minecraft == null || minecraft.options == null || minecraft.getTutorial() == null) {
            return;
        }
        trySkip(
                minecraft.isGameLoadFinished(),
                () -> minecraft.options.tutorialStep,
                minecraft.getTutorial()::setStep);
    }

    public void trySkip(
            boolean gameLoadFinished,
            Supplier<TutorialSteps> currentStep,
            Consumer<TutorialSteps> applyStep) {
        if (handled || !gameLoadFinished) {
            return;
        }
        handled = true;
        if (currentStep.get() != TutorialSteps.NONE) {
            applyStep.accept(TutorialSteps.NONE);
        }
    }
}
