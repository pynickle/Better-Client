package com.euphony.better_client.service;

import java.util.List;
import java.util.function.IntSupplier;

/**
 * Pure scroll accumulator and book page comparison logic shared by book view and edit screens.
 */
public final class BookScrollHelper {
    private BookScrollHelper() {
    }

    /**
     * Result of applying a scroll delta to the accumulated scroll progress.
     *
     * @param pageDelta positive to turn backward (scroll up), negative to turn forward (scroll down)
     * @param remainingProgress fractional progress retained for subsequent wheel events
     */
    public record ScrollStep(int pageDelta, double remainingProgress) {
    }

    /**
     * Accumulates a scroll event with symmetric {@code >= 1.0} / {@code <= -1.0} thresholds.
     */
    public static ScrollStep accumulate(
            double currentProgress,
            double horizontalAmount,
            double verticalAmount,
            boolean ctrlDown,
            int ctrlSpeedMultiplier) {
        double scrollDelta = verticalAmount + horizontalAmount;
        if (scrollDelta == 0.0) {
            return new ScrollStep(0, currentProgress);
        }

        double speedFactor = ctrlDown ? Math.max(1, ctrlSpeedMultiplier) : 1.0;
        double progress = currentProgress + scrollDelta * speedFactor;

        int pageDelta = 0;
        if (progress >= 1.0) {
            pageDelta = (int) Math.floor(progress);
            progress -= pageDelta;
        } else if (progress <= -1.0) {
            pageDelta = (int) Math.ceil(progress);
            progress -= pageDelta;
        }
        return new ScrollStep(pageDelta, progress);
    }

    /**
     * Applies accumulated scroll turns within existing page bounds and returns true only if the page changed.
     */
    public static boolean applyPageTurns(
            int pageDelta,
            IntSupplier currentPage,
            IntSupplier pageCount,
            Runnable pageBack,
            Runnable pageForward) {
        if (pageDelta == 0) {
            return false;
        }

        int before = currentPage.getAsInt();
        if (pageDelta > 0) {
            for (int i = 0; i < pageDelta && currentPage.getAsInt() > 0; i++) {
                pageBack.run();
            }
        } else {
            int maxPage = Math.max(0, pageCount.getAsInt() - 1);
            for (int i = 0; i < -pageDelta && currentPage.getAsInt() < maxPage; i++) {
                pageForward.run();
            }
        }
        return currentPage.getAsInt() != before;
    }

    /**
     * Returns an immutable copy of book pages with trailing empty pages stripped, matching vanilla's
     * {@code BookEditScreen#eraseEmptyTrailingPages} save semantics.
     */
    public static List<String> normalizePages(List<String> pages) {
        if (pages == null || pages.isEmpty()) {
            return List.of();
        }
        int end = pages.size();
        while (end > 0) {
            String page = pages.get(end - 1);
            if (page == null || page.isEmpty()) {
                end--;
            } else {
                break;
            }
        }
        return end == 0 ? List.of() : List.copyOf(pages.subList(0, end));
    }

    public static boolean hasUnsavedChanges(List<String> initialNormalizedPages, List<String> currentPages) {
        return !normalizePages(currentPages).equals(initialNormalizedPages);
    }
}
