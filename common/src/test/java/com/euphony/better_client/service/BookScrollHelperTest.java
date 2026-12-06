package com.euphony.better_client.service;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookScrollHelperTest {
    @Test
    void accumulateUsesSymmetricThresholdsForBothDirections() {
        BookScrollHelper.ScrollStep smallDown = BookScrollHelper.accumulate(0.0, 0.0, -0.5, false, 5);
        assertEquals(0, smallDown.pageDelta());
        assertEquals(-0.5, smallDown.remainingProgress(), 1e-9);

        BookScrollHelper.ScrollStep secondDown =
                BookScrollHelper.accumulate(smallDown.remainingProgress(), 0.0, -0.5, false, 5);
        assertEquals(-1, secondDown.pageDelta());
        assertEquals(0.0, secondDown.remainingProgress(), 1e-9);

        BookScrollHelper.ScrollStep smallUp = BookScrollHelper.accumulate(0.0, 0.0, 0.5, false, 5);
        assertEquals(0, smallUp.pageDelta());
        assertEquals(0.5, smallUp.remainingProgress(), 1e-9);

        BookScrollHelper.ScrollStep secondUp =
                BookScrollHelper.accumulate(smallUp.remainingProgress(), 0.0, 0.5, false, 5);
        assertEquals(1, secondUp.pageDelta());
        assertEquals(0.0, secondUp.remainingProgress(), 1e-9);
    }

    @Test
    void ctrlAcceleratesAndClampsNonPositiveMultiplier() {
        BookScrollHelper.ScrollStep fast = BookScrollHelper.accumulate(0.0, 0.0, -1.0, true, 5);
        assertEquals(-5, fast.pageDelta());

        BookScrollHelper.ScrollStep clamped = BookScrollHelper.accumulate(0.0, 0.0, -1.0, true, 0);
        assertEquals(-1, clamped.pageDelta());
    }

    @Test
    void applyPageTurnsReportsFalseAtBoundariesAndTrueWhenPageChanges() {
        AtomicInteger page = new AtomicInteger(0);
        int totalPages = 3;

        assertFalse(BookScrollHelper.applyPageTurns(
                1, page::get, () -> totalPages, page::decrementAndGet, page::incrementAndGet));
        assertEquals(0, page.get());

        assertTrue(BookScrollHelper.applyPageTurns(
                -2, page::get, () -> totalPages, page::decrementAndGet, page::incrementAndGet));
        assertEquals(2, page.get());

        assertFalse(BookScrollHelper.applyPageTurns(
                -1, page::get, () -> totalPages, page::decrementAndGet, page::incrementAndGet));
        assertEquals(2, page.get());
    }

    @Test
    void unsavedChangesFollowNormalizedBookPages() {
        List<String> initial = BookScrollHelper.normalizePages(List.of("Hello", "", ""));
        assertEquals(List.of("Hello"), initial);

        assertFalse(BookScrollHelper.hasUnsavedChanges(initial, List.of("Hello")));
        assertFalse(BookScrollHelper.hasUnsavedChanges(initial, List.of("Hello", "")));
        assertTrue(BookScrollHelper.hasUnsavedChanges(initial, List.of("Hello!")));
        assertTrue(BookScrollHelper.hasUnsavedChanges(initial, List.of("")));
        assertTrue(BookScrollHelper.hasUnsavedChanges(initial, List.of("Hello", "", "Page 3")));
    }
}
