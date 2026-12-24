package com.euphony.better_client.service;

import com.euphony.better_client.config.option.TradingHudPos;
import com.euphony.better_client.service.TradingHudLayout.Cache;
import com.euphony.better_client.service.TradingHudLayout.Frame;
import com.euphony.better_client.service.TradingHudLayout.PlacedCaption;
import com.euphony.better_client.service.TradingHudLayout.Request;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;
import java.util.function.ToIntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TradingHudLayoutTest {
    @Test
    void topLeftPinsTheFirstCostFivePixelsFromTheScreenEdge() {
        Frame frame = layout(400, 300, TradingHudPos.TOP_LEFT, 0, 0, false, List.of(""));

        assertEquals(5, frame.costX());
        assertEquals(25, frame.secondCostX());
        assertEquals(45, frame.arrowX());
        assertEquals(58, frame.resultX());
        assertEquals(7, frame.rowY());
    }

    @Test
    void topRightPinsTheResultCountFivePixelsFromTheScreenEdge() {
        Frame direct = layout(400, 300, TradingHudPos.TOP_RIGHT, 0, 0, false, List.of(""));
        Frame discounted = layout(400, 300, TradingHudPos.TOP_RIGHT, 0, 0, true, List.of(""));

        assertEquals(378, direct.resultX());
        assertEquals(378, discounted.resultX());
        assertEquals(325, direct.costX());
        assertEquals(310, discounted.costX());
        assertEquals(345, discounted.secondCostX());
        assertEquals(365, discounted.arrowX());
    }

    @Test
    void discountSpaceShiftsTheResultRightWhenTheHudIsOnTheLeft() {
        Frame frame = layout(400, 300, TradingHudPos.TOP_LEFT, 0, 0, true, List.of(""));

        assertEquals(5, frame.costX());
        assertEquals(40, frame.secondCostX());
        assertEquals(60, frame.arrowX());
        assertEquals(73, frame.resultX());
    }

    @Test
    void topLeftPlacesTheCaptionSixPixelsPastTheResult() {
        Frame frame = layout(400, 300, TradingHudPos.TOP_LEFT, 0, 0, false, List.of("Mending", "Sharpness V"));

        assertEquals(new PlacedCaption(80, 10, "Mending"), frame.captions().get(0));
        assertEquals(new PlacedCaption(80, 30, "Sharpness V"), frame.captions().get(1));
    }

    @Test
    void topRightCaptionEndsSixPixelsBeforeTheFirstCost() {
        Frame frame = layout(400, 300, TradingHudPos.TOP_RIGHT, 0, 0, false, List.of("Mending"));

        assertEquals(new PlacedCaption(312, 10, "Mending"), frame.captions().getFirst());
    }

    @Test
    void rightAnchorKeepsTheCaptionStartNextToTheFirstCost() {
        Frame frame = layout(
                100,
                300,
                TradingHudPos.TOP_RIGHT,
                0,
                0,
                false,
                List.of("Sharpness V, Knockback II"));

        assertEquals(new PlacedCaption(5, 10, "...Sharpness V"), frame.captions().getFirst());
    }

    @Test
    void leftAnchorKeepsTheCaptionStartNextToTheResult() {
        Frame frame = layout(
                99,
                300,
                TradingHudPos.TOP_LEFT,
                0,
                0,
                false,
                List.of("Sharpness V, Knockback II"));

        assertEquals(new PlacedCaption(80, 10, "Sharpness V..."), frame.captions().getFirst());
    }

    @Test
    void captionIsOmittedWhenTheEllipsisItselfDoesNotFit() {
        Frame frame = layout(88, 300, TradingHudPos.TOP_RIGHT, 0, 0, false, List.of("Mending"));

        assertEquals("", frame.captions().getFirst().text());
    }

    @Test
    void customOffsetKeepsTheFirstCostTenPixelsRightOfTheOffset() {
        Frame frame = layout(400, 300, TradingHudPos.CUSTOM, 20, 4, false, List.of("Hi"));

        assertEquals(30, frame.costX());
        assertEquals(50, frame.secondCostX());
        assertEquals(70, frame.arrowX());
        assertEquals(83, frame.resultX());
        assertEquals(11, frame.rowY());
        assertEquals(new PlacedCaption(105, 14, "Hi"), frame.captions().getFirst());
    }

    @Test
    void bottomRightPinsTheCountAndSitsFivePixelsAboveTheBottom() {
        Frame frame = layout(400, 300, TradingHudPos.BOTTOM_RIGHT, 0, 0, false, List.of("A", "B", "C"));

        assertEquals(325, frame.costX());
        assertEquals(378, frame.resultX());
        assertEquals(237, frame.rowY());
        assertEquals(new PlacedCaption(318, 240, "A"), frame.captions().get(0));
        assertEquals(260, frame.captions().get(1).y());
        assertEquals(280, frame.captions().get(2).y());
    }

    @Test
    void bottomLeftKeepsTheLeftPin() {
        Frame frame = layout(400, 300, TradingHudPos.BOTTOM_LEFT, 0, 0, false, List.of("A"));

        assertEquals(5, frame.costX());
        assertEquals(58, frame.resultX());
        assertEquals(277, frame.rowY());
        assertEquals(new PlacedCaption(80, 280, "A"), frame.captions().getFirst());
    }

    @Test
    void onlyTheFirstSevenOffersArePlaced() {
        Frame frame = layout(
                400,
                200,
                TradingHudPos.BOTTOM_LEFT,
                0,
                0,
                false,
                List.of("r0", "r1", "r2", "r3", "r4", "r5", "r6", "r7"));

        assertEquals(7, frame.captions().size());
        assertEquals("r6", frame.captions().get(6).text());
        assertEquals(57, frame.rowY());
    }

    @Test
    void anOfferWithoutEnchantmentsLeavesTheIconRowWhereItIs() {
        Frame frame = layout(400, 300, TradingHudPos.TOP_RIGHT, 0, 0, false, List.of("Mending", ""));

        assertEquals(325, frame.costX());
        assertEquals("", frame.captions().get(1).text());
    }

    @Test
    void aWideCharacterTruncatesByMeasuredWidth() {
        ToIntFunction<String> width = text -> {
            int measured = 0;
            for (int i = 0; i < text.length(); i++) {
                measured += text.charAt(i) == 'W' ? 5 : 1;
            }
            return measured;
        };
        Frame frame = TradingHudLayout.layout(new Request(
                97, 300, TradingHudPos.TOP_LEFT, 0, 0, false, List.of("WWWW"), width));

        assertEquals(new PlacedCaption(80, 10, "W..."), frame.captions().getFirst());
    }

    @Test
    void rightSideTradingHudAnchorMeasuresUnclippedCaptionOnceAndSkipsEmptyCaptions() {
        AtomicInteger measurements = new AtomicInteger();
        ToIntFunction<String> width = text -> {
            measurements.incrementAndGet();
            return text.length();
        };

        Frame frame = TradingHudLayout.layout(new Request(
                400, 300, TradingHudPos.TOP_RIGHT, 0, 0, false, List.of("Mending", ""), width));

        assertEquals(new PlacedCaption(312, 10, "Mending"), frame.captions().get(0));
        assertEquals(new PlacedCaption(319, 30, ""), frame.captions().get(1));
        assertEquals(1, measurements.get());
    }

    @Test
    void rightSideTradingHudAnchorDoesNotRemeasureFittedTruncatedCaption() {
        List<String> measured = new ArrayList<>();
        ToIntFunction<String> width = text -> {
            measured.add(text);
            return text.length();
        };

        Frame frame = TradingHudLayout.layout(new Request(
                100,
                300,
                TradingHudPos.TOP_RIGHT,
                0,
                0,
                false,
                List.of("Sharpness V, Knockback II"),
                width));

        assertEquals(new PlacedCaption(5, 10, "...Sharpness V"), frame.captions().getFirst());
        long fittedMeasurements = measured.stream()
                .filter("...Sharpness V"::equals)
                .count();
        assertEquals(1, fittedMeasurements);
    }

    @Test
    void rightSideTradingHudAnchorMeasuresEllipsisOnlyAndOmittedCaptionsWithoutExtraPass() {
        List<String> ellipsisOnlyMeasured = new ArrayList<>();
        ToIntFunction<String> ellipsisOnlyWidth = text -> {
            ellipsisOnlyMeasured.add(text);
            return text.length();
        };
        // screenWidth = 89 -> costX = 14 -> captionRight = 8 -> maxWidth = 3 (exact width of "...")
        Frame ellipsisOnly = TradingHudLayout.layout(new Request(
                89, 300, TradingHudPos.TOP_RIGHT, 0, 0, false, List.of("Mending"), ellipsisOnlyWidth));
        assertEquals(new PlacedCaption(5, 10, "..."), ellipsisOnly.captions().getFirst());
        assertEquals(1, ellipsisOnlyMeasured.stream().filter("..."::equals).count());

        AtomicInteger omittedCalls = new AtomicInteger();
        ToIntFunction<String> omittedWidth = text -> {
            omittedCalls.incrementAndGet();
            return text.length();
        };
        // screenWidth = 88 -> costX = 13 -> captionRight = 7 -> maxWidth = 2 ("..." does not fit)
        Frame omitted = TradingHudLayout.layout(new Request(
                88, 300, TradingHudPos.TOP_RIGHT, 0, 0, false, List.of("Mending"), omittedWidth));
        assertEquals(new PlacedCaption(7, 10, ""), omitted.captions().getFirst());
        assertEquals(2, omittedCalls.get());
    }

    @Test
    void cacheReusesFrameWithoutRemeasuringWhenInputsAreUnchanged() {
        Cache<FakeFont> cache = new Cache<>(FakeFont::width);
        FakeFont font = new FakeFont(1);
        List<String> captions = List.of("Mending", "Sharpness V, Knockback II", "");

        Frame first = cache.layout(
                120, 300, TradingHudPos.TOP_RIGHT, 0, 0, true, captions.size(), captions, font);
        int initialMeasurements = font.measurements;
        assertTrue(initialMeasurements > 0);

        Frame second = cache.layout(
                120, 300, TradingHudPos.TOP_RIGHT, 0, 0, true, captions.size(), captions, font);

        assertSame(first, second);
        assertEquals(initialMeasurements, font.measurements);
    }

    @Test
    void cacheInvalidatesOnEveryLayoutKeyChangeAndExplicitReset() {
        Cache<FakeFont> cache = new Cache<>(FakeFont::width);
        FakeFont font = new FakeFont(1);
        List<String> captions = List.of("Mending", "Unbreaking III");

        Frame baseline = cache.layout(
                400, 300, TradingHudPos.CUSTOM, 10, 20, false, captions.size(), captions, font);

        // screenWidth change only
        Frame wider = cache.layout(
                500, 300, TradingHudPos.CUSTOM, 10, 20, false, captions.size(), captions, font);
        assertNotSame(baseline, wider);

        // screenHeight change only
        Frame taller = cache.layout(
                500, 400, TradingHudPos.CUSTOM, 10, 20, false, captions.size(), captions, font);
        assertNotSame(wider, taller);

        // xOffset change only (still CUSTOM)
        Frame customX = cache.layout(
                500, 400, TradingHudPos.CUSTOM, 35, 20, false, captions.size(), captions, font);
        assertNotSame(taller, customX);
        assertEquals(45, customX.costX());

        // yOffset change only
        Frame customY = cache.layout(
                500, 400, TradingHudPos.CUSTOM, 35, 44, false, captions.size(), captions, font);
        assertNotSame(customX, customY);
        assertEquals(51, customY.rowY());

        // direct-cost / discount space mode change only
        Frame withDiscount = cache.layout(
                500, 400, TradingHudPos.CUSTOM, 35, 44, true, captions.size(), captions, font);
        assertNotSame(customY, withDiscount);
        assertEquals(customY.resultX() + 15, withDiscount.resultX());

        // trading HUD anchor change only
        Frame bottomRight = cache.layout(
                500, 400, TradingHudPos.BOTTOM_RIGHT, 35, 44, true, captions.size(), captions, font);
        assertNotSame(withDiscount, bottomRight);
        assertEquals(410, bottomRight.costX());

        // offerCount change only
        Frame moreOffers = cache.layout(
                500, 400, TradingHudPos.BOTTOM_RIGHT, 35, 44, true, 3, captions, font);
        assertNotSame(bottomRight, moreOffers);
        assertEquals(3, moreOffers.captions().size());
        assertEquals("", moreOffers.captions().get(2).text());

        // captions list change only (same offerCount = 3)
        List<String> updatedCaptions = List.of("Silk Touch", "Fortune III", "Mending");
        Frame changedCaptions = cache.layout(
                500, 400, TradingHudPos.BOTTOM_RIGHT, 35, 44, true, 3, updatedCaptions, font);
        assertNotSame(moreOffers, changedCaptions);
        assertEquals("Silk Touch", changedCaptions.captions().get(0).text());

        // font instance change only (wider glyphs shift right-side caption left)
        FakeFont wideFont = new FakeFont(2);
        Frame changedFont = cache.layout(
                500, 400, TradingHudPos.BOTTOM_RIGHT, 35, 44, true, 3, updatedCaptions, wideFont);
        assertNotSame(changedCaptions, changedFont);
        assertEquals(
                changedCaptions.captions().get(0).x() - "Silk Touch".length(),
                changedFont.captions().get(0).x());

        // explicit invalidation (merchant offer update / reset)
        int beforeInvalidate = wideFont.measurements;
        cache.invalidate();
        Frame afterInvalidate = cache.layout(
                500, 400, TradingHudPos.BOTTOM_RIGHT, 35, 44, true, 3, updatedCaptions, wideFont);
        assertNotSame(changedFont, afterInvalidate);
        assertEquals(changedFont, afterInvalidate);
        assertTrue(wideFont.measurements > beforeInvalidate);
    }

    @Test
    void cacheDetectsInPlaceMutationOfMutableCaptionsListAndHandlesNullEntries() {
        Cache<FakeFont> cache = new Cache<>(FakeFont::width);
        FakeFont font = new FakeFont(1);
        List<String> mutableCaptions = new ArrayList<>(Arrays.asList("Mending", null));

        Frame first = cache.layout(
                400, 300, TradingHudPos.TOP_LEFT, 0, 0, false, 2, mutableCaptions, font);
        assertEquals("Mending", first.captions().get(0).text());
        assertEquals("", first.captions().get(1).text());

        int measurementsAfterFirst = font.measurements;
        Frame hit = cache.layout(
                400, 300, TradingHudPos.TOP_LEFT, 0, 0, false, 2, mutableCaptions, font);
        assertSame(first, hit);
        assertEquals(measurementsAfterFirst, font.measurements);

        mutableCaptions.set(0, "Efficiency V");
        Frame afterMutation = cache.layout(
                400, 300, TradingHudPos.TOP_LEFT, 0, 0, false, 2, mutableCaptions, font);
        assertNotSame(first, afterMutation);
        assertEquals("Efficiency V", afterMutation.captions().get(0).text());
    }

    @Test
    void cachedLayoutMatchesDirectLayoutAcrossAllTradingHudAnchorPresetsAndDiscountModes() {
        Cache<FakeFont> cache = new Cache<>(FakeFont::width);
        FakeFont font = new FakeFont(6);
        List<String> captions = List.of(
                "Sharpness V, Unbreaking III, Looting III, Sweeping Edge III",
                "",
                "Protection IV, Thorns III, Mending",
                "Fortune III",
                "Silk Touch, Efficiency V",
                "Feather Falling IV, Depth Strider III, Soul Speed III",
                "Power V, Punch II, Flame, Infinity",
                "Ignored Eighth Offer");

        for (TradingHudPos pos : TradingHudPos.values()) {
            for (boolean discountSpace : new boolean[] {false, true}) {
                for (int width : new int[] {95, 160, 420}) {
                    int xOff = pos == TradingHudPos.CUSTOM ? 24 : 0;
                    int yOff = pos == TradingHudPos.CUSTOM ? 12 : 0;
                    Frame direct = TradingHudLayout.layout(
                            new Request(width, 240, pos, xOff, yOff, discountSpace, captions, font::width));
                    Frame cached = cache.layout(
                            width, 240, pos, xOff, yOff, discountSpace, captions.size(), captions, font);
                    assertEquals(direct, cached, () -> "Mismatch for " + pos + " discount=" + discountSpace + " w=" + width);
                }
            }
        }
    }

    @Test
    void cachedLayoutIsSignificantlyFasterThanUncachedLayoutOnRepeatedRenderFrames() {
        List<String> captions = List.of(
                "Sharpness V, Unbreaking III, Looting III, Fire Aspect II, Sweeping Edge III",
                "Protection IV, Respiration III, Aqua Affinity, Unbreaking III, Mending",
                "Efficiency V, Fortune III, Unbreaking III, Mending",
                "Feather Falling IV, Depth Strider III, Soul Speed III, Protection IV",
                "",
                "Power V, Punch II, Flame, Unbreaking III, Mending",
                "Silk Touch, Efficiency V, Unbreaking III");
        RealisticFont font = new RealisticFont();
        int framesPerSample = 400;
        int warmupRounds = 4;
        int measuredSamples = 7;

        for (int i = 0; i < warmupRounds; i++) {
            runLegacyRenderFrames(captions, font, framesPerSample);
            runCachedRenderFrames(captions, font, framesPerSample);
        }

        long[] legacyNanos = new long[measuredSamples];
        long[] cachedNanos = new long[measuredSamples];
        long legacyChecksum = 0L;
        long cachedChecksum = 0L;

        for (int i = 0; i < measuredSamples; i++) {
            if ((i & 1) == 0) {
                legacyChecksum ^= recordElapsedNanos(
                        legacyNanos, i, () -> runLegacyRenderFrames(captions, font, framesPerSample));
                cachedChecksum ^= recordElapsedNanos(
                        cachedNanos, i, () -> runCachedRenderFrames(captions, font, framesPerSample));
            } else {
                cachedChecksum ^= recordElapsedNanos(
                        cachedNanos, i, () -> runCachedRenderFrames(captions, font, framesPerSample));
                legacyChecksum ^= recordElapsedNanos(
                        legacyNanos, i, () -> runLegacyRenderFrames(captions, font, framesPerSample));
            }
        }

        assertEquals(legacyChecksum, cachedChecksum);

        long legacyMedian = median(legacyNanos);
        long cachedMedian = median(cachedNanos);
        assertTrue(
                cachedMedian * 10L <= legacyMedian * 9L,
                () -> "Expected >= 10% speedup on repeated frames, got legacyMedian="
                        + legacyMedian + "ns vs cachedMedian=" + cachedMedian + "ns");
    }

    private static long runLegacyRenderFrames(List<String> captions, RealisticFont font, int frames) {
        long checksum = 0L;
        for (int f = 0; f < frames; f++) {
            List<String> copy = new ArrayList<>(captions.size());
            for (int index = 0; index < captions.size(); index++) {
                copy.add(captions.get(index));
            }
            Frame frame = legacyLayout(220, 240, TradingHudPos.TOP_RIGHT, 0, 0, true, copy, font::width);
            checksum += frameChecksum(frame);
        }
        return checksum;
    }

    private static long runCachedRenderFrames(List<String> captions, RealisticFont font, int frames) {
        Cache<RealisticFont> cache = new Cache<>(RealisticFont::width);
        long checksum = 0L;
        for (int f = 0; f < frames; f++) {
            Frame frame = cache.layout(
                    220,
                    240,
                    TradingHudPos.TOP_RIGHT,
                    0,
                    0,
                    true,
                    captions.size(),
                    captions,
                    font);
            checksum += frameChecksum(frame);
        }
        return checksum;
    }

    private static long frameChecksum(Frame frame) {
        long sum = frame.costX() + frame.secondCostX() + frame.arrowX() + frame.resultX() + frame.rowY();
        List<PlacedCaption> captions = frame.captions();
        for (int i = 0; i < captions.size(); i++) {
            PlacedCaption c = captions.get(i);
            sum = sum * 31L + c.x() + c.y() + c.text().length();
        }
        return sum;
    }

    private static Frame legacyLayout(
            int screenWidth,
            int screenHeight,
            TradingHudPos position,
            int xOffset,
            int yOffset,
            boolean showDiscountSpace,
            List<String> captions,
            ToIntFunction<String> textWidth) {
        int rows = Math.min(captions.size(), 7);
        int extra = showDiscountSpace ? 15 : 0;
        int costX = switch (position) {
            case TOP_LEFT, BOTTOM_LEFT -> 5;
            case TOP_RIGHT, BOTTOM_RIGHT -> screenWidth - 5 - 17 - 53 - extra;
            case CUSTOM -> xOffset + 10;
        };
        int resultX = costX + 53 + extra;
        int rowY = (switch (position) {
            case BOTTOM_LEFT, BOTTOM_RIGHT -> screenHeight - rows * 20 - 5;
            case CUSTOM -> 5 + yOffset;
            case TOP_LEFT, TOP_RIGHT -> 5;
        }) + 2;
        boolean captionBeforeCosts = position == TradingHudPos.TOP_RIGHT || position == TradingHudPos.BOTTOM_RIGHT;
        int captionRight = costX - 6;
        int captionLeft = resultX + 16 + 6;

        List<PlacedCaption> placed = new ArrayList<>(rows);
        for (int row = 0; row < rows; row++) {
            String raw = captions.get(row);
            if (raw == null) {
                raw = "";
            }
            int maxWidth = captionBeforeCosts ? captionRight - 5 : screenWidth - 5 - captionLeft;
            String fitted = legacyFit(raw, maxWidth, textWidth, captionBeforeCosts);
            int x = captionBeforeCosts ? captionRight - textWidth.applyAsInt(fitted) : captionLeft;
            placed.add(new PlacedCaption(x, rowY + 3 + row * 20, fitted));
        }
        return new Frame(costX, costX + 20 + extra, costX + 40 + extra, resultX, rowY, List.copyOf(placed));
    }

    private static String legacyFit(
            String text, int maxWidth, ToIntFunction<String> textWidth, boolean ellipsisOnTheLeft) {
        if (text.isEmpty() || maxWidth < 0) {
            return "";
        }
        if (textWidth.applyAsInt(text) <= maxWidth) {
            return text;
        }
        if (textWidth.applyAsInt("...") > maxWidth) {
            return "";
        }
        int low = 0;
        int high = text.length();
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            String candidate = ellipsisOnTheLeft
                    ? "..." + text.substring(0, mid)
                    : text.substring(0, mid) + "...";
            if (textWidth.applyAsInt(candidate) <= maxWidth) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        if (low == 0) {
            return "...";
        }
        return ellipsisOnTheLeft ? "..." + text.substring(0, low) : text.substring(0, low) + "...";
    }

    private static long recordElapsedNanos(long[] target, int index, LongSupplier work) {
        long start = System.nanoTime();
        long result = work.getAsLong();
        target[index] = System.nanoTime() - start;
        return result;
    }

    private static long median(long[] samples) {
        long[] copy = Arrays.copyOf(samples, samples.length);
        Arrays.sort(copy);
        return copy[copy.length / 2];
    }

    private static final class FakeFont {
        private final int pixelsPerChar;
        private int measurements;

        private FakeFont(int pixelsPerChar) {
            this.pixelsPerChar = pixelsPerChar;
        }

        private int width(String text) {
            measurements++;
            return text.length() * pixelsPerChar;
        }
    }

    private static final class RealisticFont {
        private int width(String text) {
            int total = 0;
            for (int i = 0; i < text.length(); i++) {
                char ch = text.charAt(i);
                total += switch (ch) {
                    case 'i', 'l', '.', ',', ' ' -> 3;
                    case 'I', 't' -> 4;
                    default -> 6;
                };
            }
            return total;
        }
    }

    private static Frame layout(
            int screenWidth,
            int screenHeight,
            TradingHudPos position,
            int xOffset,
            int yOffset,
            boolean showDiscountSpace,
            List<String> captions) {
        return TradingHudLayout.layout(new Request(
                screenWidth,
                screenHeight,
                position,
                xOffset,
                yOffset,
                showDiscountSpace,
                captions,
                TradingHudLayoutTest::onePixelPerCharacter));
    }

    private static int onePixelPerCharacter(String text) {
        return text.length();
    }
}
