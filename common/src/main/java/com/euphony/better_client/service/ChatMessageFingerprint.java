package com.euphony.better_client.service;

import com.euphony.better_client.client.events.BeautifiedChatEvent;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Computes rich-text semantic fingerprints for message stacking and synthesizes
 * display-only components with the stack counter without mutating the source message.
 */
public final class ChatMessageFingerprint {
    private static final char OBJECT_PLACEHOLDER = '\uFFFC';

    private ChatMessageFingerprint() {
    }

    public static Analysis analyze(Component content, GuiMessageSource source, GuiMessageTag tag) {
        if (content == null) {
            return new Analysis(null, false);
        }

        List<StyledRun> rawRuns = new ArrayList<>();
        LeadingScanState scanState = new LeadingScanState();
        collectRuns(content, Style.EMPTY, rawRuns, scanState);

        List<StyledRun> normalizedRuns = scanState.skippedOwnTimestamp ? rawRuns : stripExternalTimestamp(rawRuns);
        List<StyledRun> coalesced = coalesceRuns(normalizedRuns);

        if (MessageStacker.isExcludedPlainText(joinRuns(coalesced))) {
            return new Analysis(null, false);
        }

        return new Analysis(new Fingerprint(List.copyOf(coalesced), source, tag), true);
    }

    public static Component synthesizeDisplay(Component original, String legacyCounter, Component hoverTooltip) {
        if (original == null || legacyCounter == null || legacyCounter.isEmpty()) {
            return original;
        }

        HoverEvent hover = hoverTooltip == null ? null : new HoverEvent.ShowText(hoverTooltip);
        Component body = hover == null ? original : replaceLeadingOwnTimestampHover(original, hover);
        MutableComponent badge = HistoryBoundaryRenderer.legacyLine(legacyCounter);
        if (badge.getString().isEmpty()) {
            return body;
        }
        if (hover != null) {
            badge.setStyle(Style.EMPTY.withHoverEvent(hover));
        }

        return Component.empty()
                .append(body)
                .append(Component.literal(" ").setStyle(Style.EMPTY))
                .append(badge);
    }

    private static void collectRuns(
            Component node, Style parentStyle, List<StyledRun> out, LeadingScanState scanState) {
        if (!scanState.skippedOwnTimestamp
                && !scanState.sawBodyText
                && BeautifiedChatEvent.isOwnTimestampComponent(node)) {
            scanState.skippedOwnTimestamp = true;
            return;
        }

        Style resolved = node.getStyle().applyTo(parentStyle);
        node.getContents().visitUnbounded(
                (style, text) -> {
                    if (!text.isEmpty()) {
                        out.add(new StyledRun(text, style));
                        if (containsNonLeadingBodyChar(text)) {
                            scanState.sawBodyText = true;
                        }
                    }
                    return Optional.empty();
                },
                resolved);
        for (Component sibling : node.getSiblings()) {
            collectRuns(sibling, resolved, out, scanState);
        }
    }

    private static List<StyledRun> stripExternalTimestamp(List<StyledRun> runs) {
        if (runs.isEmpty()) {
            return runs;
        }

        String text = joinRuns(runs);

        // Preserve leading object placeholders (e.g. Chat Heads BEFORE_LINE PlayerSprite)
        // and any surrounding whitespace before checking for an external timestamp.
        int scanStart = 0;
        while (scanStart < text.length()) {
            char ch = text.charAt(scanStart);
            if (ch == OBJECT_PLACEHOLDER || Character.isWhitespace(ch)) {
                scanStart++;
            } else {
                break;
            }
        }

        int stripLength = MessageStacker.leadingTimestampLength(text.substring(scanStart));
        if (stripLength <= 0) {
            return runs;
        }

        int stripStart = scanStart;
        int stripEnd = scanStart + stripLength;
        List<StyledRun> trimmed = new ArrayList<>(runs.size());
        int cursor = 0;
        for (StyledRun run : runs) {
            String value = run.text();
            int runStart = cursor;
            int runEnd = cursor + value.length();
            cursor = runEnd;

            if (runEnd <= stripStart || runStart >= stripEnd) {
                trimmed.add(run);
                continue;
            }
            if (runStart < stripStart) {
                trimmed.add(new StyledRun(value.substring(0, stripStart - runStart), run.style()));
            }
            if (runEnd > stripEnd) {
                trimmed.add(new StyledRun(value.substring(stripEnd - runStart), run.style()));
            }
        }
        return trimmed;
    }

    private static List<StyledRun> coalesceRuns(List<StyledRun> runs) {
        if (runs.isEmpty()) {
            return List.of();
        }
        List<StyledRun> result = new ArrayList<>(runs.size());
        StringBuilder currentText = new StringBuilder();
        Style currentStyle = null;
        for (StyledRun run : runs) {
            if (run.text().isEmpty()) {
                continue;
            }
            if (currentStyle == null) {
                currentStyle = run.style();
                currentText.append(run.text());
            } else if (currentStyle.equals(run.style())) {
                currentText.append(run.text());
            } else {
                result.add(new StyledRun(currentText.toString(), currentStyle));
                currentText.setLength(0);
                currentStyle = run.style();
                currentText.append(run.text());
            }
        }
        if (currentStyle != null && !currentText.isEmpty()) {
            result.add(new StyledRun(currentText.toString(), currentStyle));
        }
        return result;
    }

    private static String joinRuns(List<StyledRun> runs) {
        StringBuilder builder = new StringBuilder();
        for (StyledRun run : runs) {
            builder.append(run.text());
        }
        return builder.toString();
    }

    private static boolean containsNonLeadingBodyChar(String text) {
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch != OBJECT_PLACEHOLDER && !Character.isWhitespace(ch)) {
                return true;
            }
        }
        return false;
    }

    private static Component replaceLeadingOwnTimestampHover(Component node, HoverEvent newHover) {
        LeadingScanState probe = new LeadingScanState();
        if (!hasLeadingOwnTimestamp(node, probe)) {
            return node;
        }
        LeadingScanState state = new LeadingScanState();
        return copyWithUpdatedTimestampHover(node, newHover, state);
    }

    private static boolean hasLeadingOwnTimestamp(Component node, LeadingScanState state) {
        if (state.sawBodyText) {
            return false;
        }
        if (BeautifiedChatEvent.isOwnTimestampComponent(node)) {
            return true;
        }
        node.getContents().visitUnbounded(
                (style, text) -> {
                    if (containsNonLeadingBodyChar(text)) {
                        state.sawBodyText = true;
                    }
                    return Optional.empty();
                },
                Style.EMPTY);
        if (state.sawBodyText) {
            return false;
        }
        for (Component sibling : node.getSiblings()) {
            if (hasLeadingOwnTimestamp(sibling, state)) {
                return true;
            }
            if (state.sawBodyText) {
                return false;
            }
        }
        return false;
    }

    private static Component copyWithUpdatedTimestampHover(
            Component node, HoverEvent newHover, LeadingScanState state) {
        if (!state.skippedOwnTimestamp && !state.sawBodyText && BeautifiedChatEvent.isOwnTimestampComponent(node)) {
            state.skippedOwnTimestamp = true;
            return node.plainCopy().setStyle(node.getStyle().withHoverEvent(newHover));
        }
        node.getContents().visitUnbounded(
                (style, text) -> {
                    if (containsNonLeadingBodyChar(text)) {
                        state.sawBodyText = true;
                    }
                    return Optional.empty();
                },
                Style.EMPTY);
        if (node.getSiblings().isEmpty()) {
            return node;
        }
        MutableComponent copy = node.plainCopy().setStyle(node.getStyle());
        for (Component sibling : node.getSiblings()) {
            copy.append(
                    state.skippedOwnTimestamp || state.sawBodyText
                            ? sibling
                            : copyWithUpdatedTimestampHover(sibling, newHover, state));
        }
        return copy;
    }

    private static final class LeadingScanState {
        boolean skippedOwnTimestamp;
        boolean sawBodyText;
    }

    public record StyledRun(String text, Style style) {
    }

    public record Fingerprint(List<StyledRun> runs, GuiMessageSource source, GuiMessageTag tag) {
    }

    public record Analysis(Fingerprint fingerprint, boolean stackable) {
    }
}
