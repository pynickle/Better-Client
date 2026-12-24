package com.euphony.better_client.service;

import com.euphony.better_client.config.option.TradingHudPos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.ToIntFunction;

/**
 * Places one trading HUD icon row and its enchantment captions.
 * Callers supply the screen, the trading HUD anchor, and a text measurer. The layout does not draw.
 */
public final class TradingHudLayout {
    public static final int ROW_STRIDE = 20;

    private static final int SCREEN_MARGIN = 5;
    private static final int CAPTION_GAP = 6;
    private static final int DISCOUNT_SPACE = 15;
    /** Right edge of an item count. {@code GuiGraphicsExtractor#itemCount} draws that edge at {@code x + 17}. */
    private static final int COUNT_RIGHT = 17;
    private static final int RESULT_WIDTH = 16;
    private static final int SECOND_COST_DX = 20;
    private static final int ARROW_DX = 40;
    private static final int RESULT_DX = 53;
    private static final int ITEM_Y = 2;
    private static final int CAPTION_DY = 3;
    private static final int MAX_ROWS = 7;
    private static final int CUSTOM_COST_DX = 10;
    private static final String ELLIPSIS = "...";

    private TradingHudLayout() {}

    public static Frame layout(Request request) {
        List<String> captions = request.captions();
        return compute(
                request.screenWidth(),
                request.screenHeight(),
                request.position(),
                request.xOffset(),
                request.yOffset(),
                request.showDiscountSpace(),
                captions.size(),
                captions,
                request.textWidth(),
                ToIntFunction::applyAsInt);
    }

    private static <F> Frame compute(
            int screenWidth,
            int screenHeight,
            TradingHudPos position,
            int xOffset,
            int yOffset,
            boolean showDiscountSpace,
            int offerCount,
            List<String> captions,
            F font,
            TextWidth<F> textWidth) {
        int rows = Math.max(0, Math.min(offerCount, MAX_ROWS));
        int extra = showDiscountSpace ? DISCOUNT_SPACE : 0;
        int costX = costX(screenWidth, position, xOffset, extra);
        int resultX = costX + RESULT_DX + extra;
        int rowY = rowOrigin(screenHeight, position, yOffset, rows) + ITEM_Y;
        if (rows == 0) {
            return new Frame(
                    costX,
                    costX + SECOND_COST_DX + extra,
                    costX + ARROW_DX + extra,
                    resultX,
                    rowY,
                    List.of());
        }

        boolean captionBeforeCosts = position == TradingHudPos.TOP_RIGHT
                || position == TradingHudPos.BOTTOM_RIGHT;
        int captionRight = costX - CAPTION_GAP;
        int captionLeft = resultX + RESULT_WIDTH + CAPTION_GAP;
        int maxWidth = captionBeforeCosts
                ? captionRight - SCREEN_MARGIN
                : screenWidth - SCREEN_MARGIN - captionLeft;

        int captionCount = captions.size();
        PlacedCaption[] placed = new PlacedCaption[rows];
        for (int row = 0; row < rows; row++) {
            String raw = row < captionCount ? captions.get(row) : "";
            if (raw == null) {
                raw = "";
            }
            FittedCaption fitted = fit(raw, maxWidth, font, textWidth, captionBeforeCosts);
            int x = captionBeforeCosts ? captionRight - fitted.width() : captionLeft;
            placed[row] = new PlacedCaption(x, rowY + CAPTION_DY + row * ROW_STRIDE, fitted.text());
        }
        return new Frame(
                costX,
                costX + SECOND_COST_DX + extra,
                costX + ARROW_DX + extra,
                resultX,
                rowY,
                Collections.unmodifiableList(Arrays.asList(placed)));
    }

    private static int costX(int screenWidth, TradingHudPos position, int xOffset, int extra) {
        return switch (position) {
            case TOP_LEFT, BOTTOM_LEFT -> SCREEN_MARGIN;
            case TOP_RIGHT, BOTTOM_RIGHT ->
                    screenWidth - SCREEN_MARGIN - COUNT_RIGHT - RESULT_DX - extra;
            case CUSTOM -> xOffset + CUSTOM_COST_DX;
        };
    }

    private static int rowOrigin(int screenHeight, TradingHudPos position, int yOffset, int rows) {
        return switch (position) {
            case BOTTOM_LEFT, BOTTOM_RIGHT -> screenHeight - rows * ROW_STRIDE - SCREEN_MARGIN;
            case CUSTOM -> SCREEN_MARGIN + yOffset;
            case TOP_LEFT, TOP_RIGHT -> SCREEN_MARGIN;
        };
    }

    private static <F> FittedCaption fit(
            String text, int maxWidth, F font, TextWidth<F> textWidth, boolean ellipsisOnTheLeft) {
        if (text.isEmpty() || maxWidth < 0) {
            return FittedCaption.EMPTY;
        }
        int fullWidth = textWidth.measure(font, text);
        if (fullWidth <= maxWidth) {
            return new FittedCaption(text, fullWidth);
        }
        int ellipsisWidth = textWidth.measure(font, ELLIPSIS);
        if (ellipsisWidth > maxWidth) {
            return FittedCaption.EMPTY;
        }
        String bestText = ELLIPSIS;
        int bestWidth = ellipsisWidth;
        int low = 0;
        int high = text.length() - 1;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            String candidate = ellipsisOnTheLeft
                    ? ELLIPSIS + text.substring(0, mid)
                    : text.substring(0, mid) + ELLIPSIS;
            int candidateWidth = textWidth.measure(font, candidate);
            if (candidateWidth <= maxWidth) {
                low = mid;
                bestText = candidate;
                bestWidth = candidateWidth;
            } else {
                high = mid - 1;
            }
        }
        return new FittedCaption(bestText, bestWidth);
    }

    private static boolean captionsMatch(List<String> cached, List<String> current) {
        return cached == current || cached.equals(current);
    }

    private static List<String> snapshotCaptions(List<String> captions) {
        if (captions.isEmpty()) {
            return List.of();
        }
        try {
            return List.copyOf(captions);
        } catch (NullPointerException ignored) {
            return Collections.unmodifiableList(new ArrayList<>(captions));
        }
    }

    @FunctionalInterface
    public interface TextWidth<F> {
        int measure(F font, String text);
    }

    public static final class Cache<F> {
        private final TextWidth<F> textWidth;
        private Frame cachedFrame;
        private int screenWidth;
        private int screenHeight;
        private TradingHudPos position;
        private int xOffset;
        private int yOffset;
        private boolean showDiscountSpace;
        private int offerCount;
        private List<String> captions;
        private F font;

        public Cache(TextWidth<F> textWidth) {
            this.textWidth = Objects.requireNonNull(textWidth, "textWidth");
        }

        public Frame layout(
                int screenWidth,
                int screenHeight,
                TradingHudPos position,
                int xOffset,
                int yOffset,
                boolean showDiscountSpace,
                int offerCount,
                List<String> captions,
                F font) {
            List<String> safeCaptions = captions == null ? List.of() : captions;
            if (cachedFrame != null
                    && this.offerCount == offerCount
                    && this.screenWidth == screenWidth
                    && this.screenHeight == screenHeight
                    && this.position == position
                    && this.xOffset == xOffset
                    && this.yOffset == yOffset
                    && this.showDiscountSpace == showDiscountSpace
                    && this.font == font
                    && captionsMatch(this.captions, safeCaptions)) {
                return cachedFrame;
            }

            Frame frame = compute(
                    screenWidth,
                    screenHeight,
                    position,
                    xOffset,
                    yOffset,
                    showDiscountSpace,
                    offerCount,
                    safeCaptions,
                    font,
                    textWidth);
            this.screenWidth = screenWidth;
            this.screenHeight = screenHeight;
            this.position = position;
            this.xOffset = xOffset;
            this.yOffset = yOffset;
            this.showDiscountSpace = showDiscountSpace;
            this.offerCount = offerCount;
            this.captions = snapshotCaptions(safeCaptions);
            this.font = font;
            this.cachedFrame = frame;
            return frame;
        }

        public void invalidate() {
            this.cachedFrame = null;
            this.position = null;
            this.captions = null;
            this.font = null;
        }
    }

    private record FittedCaption(String text, int width) {
        private static final FittedCaption EMPTY = new FittedCaption("", 0);
    }

    public record Request(
            int screenWidth,
            int screenHeight,
            TradingHudPos position,
            int xOffset,
            int yOffset,
            boolean showDiscountSpace,
            List<String> captions,
            ToIntFunction<String> textWidth) {}

    public record Frame(int costX, int secondCostX, int arrowX, int resultX, int rowY, List<PlacedCaption> captions) {}

    public record PlacedCaption(int x, int y, String text) {}
}
