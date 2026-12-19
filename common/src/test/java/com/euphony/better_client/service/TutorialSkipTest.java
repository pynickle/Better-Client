package com.euphony.better_client.service;

import net.minecraft.client.tutorial.TutorialSteps;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TutorialSkipTest {
    @Test
    void defersUntilGameLoadFinishesThenSkipsOnce() {
        TutorialSkip tutorialSkip = new TutorialSkip();
        AtomicReference<TutorialSteps> currentStep = new AtomicReference<>(TutorialSteps.MOVEMENT);
        List<TutorialSteps> applied = new ArrayList<>();

        tutorialSkip.trySkip(false, currentStep::get, step -> {
            applied.add(step);
            currentStep.set(step);
        });
        assertEquals(List.of(), applied);

        tutorialSkip.trySkip(true, currentStep::get, step -> {
            applied.add(step);
            currentStep.set(step);
        });
        assertEquals(List.of(TutorialSteps.NONE), applied);

        currentStep.set(TutorialSteps.FIND_TREE);
        tutorialSkip.trySkip(true, currentStep::get, applied::add);
        assertEquals(List.of(TutorialSteps.NONE), applied);
    }

    @Test
    void doesNotSaveOptionsWhenTutorialStepIsAlreadyNone() {
        TutorialSkip tutorialSkip = new TutorialSkip();
        List<TutorialSteps> applied = new ArrayList<>();

        tutorialSkip.trySkip(true, () -> TutorialSteps.NONE, applied::add);
        assertEquals(List.of(), applied);

        tutorialSkip.trySkip(true, () -> TutorialSteps.MOVEMENT, applied::add);
        assertEquals(List.of(), applied);
    }
}
