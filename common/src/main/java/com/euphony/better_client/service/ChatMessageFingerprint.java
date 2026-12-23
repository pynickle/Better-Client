package com.euphony.better_client.service;

import com.euphony.better_client.client.events.BeautifiedChatEvent;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.StringDecomposer;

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
        boolean[] skippedOwnTimestamp = {false};
        collectRuns(content, Style.EMPTY, rawRuns, skippedOwnTimestamp);

        List<StyledRun> normalizedRuns = skippedOwnTimestamp[0] ? rawRuns : stripExternalTimestamp(rawRuns);
        List<StyledRun> coalesced = coalesceRuns(normalizedRuns);

        StringBuilder plain = new StringBuilder();
        for (StyledRun run : coalesced) {
            plain.append(run.text());
        }
        if (MessageStacker.isExcludedPlainText(plain.toString())) {
            return new Analysis(null, false);
        }

        return new Analysis(new Fingerprint(List.copyOf(coalesced), source, tag), true);
    }

    public static Component synthesizeDisplay(Component original, String legacyCounter, Component hoverTooltip) {
        if (original == null || legacyCounter == null || legacyCounter.isEmpty()) {
            return original;
        }

        HoverEvent hover = hoverTooltip == null ? null : new HoverEvent.ShowText(hoverTooltip);
        Component body = hover == null ? original : replaceFirstOwnTimestampHover(original, hover);
        MutableComponent badge = parseLegacyStyledComponent(legacyCounter);
        if (hover != null) {
            badge.setStyle(Style.EMPTY.withHoverEvent(hover));
        }

        return Component.empty()
                .append(body)
                .append(Component.literal(" ").setStyle(Style.EMPTY))
                .append(badge);
    }

    private static void collectRuns(
            Component node, Style parentStyle, List<StyledRun> out, boolean[] skippedOwnTimestamp) {
        if (!skippedOwnTimestamp[0] && BeautifiedChatEvent.isOwnTimestampComponent(node)) {
            skippedOwnTimestamp[0] = true;
            return;
        }

        Style resolved = node.getStyle().applyTo(parentStyle);
        node.getContents().visitUnbounded(
                (style, text) -> {
                    if (!text.isEmpty()) {
                        out.add(new StyledRun(text, style));
                    }
                    return Optional.empty();
                },
                resolved);
        for (Component sibling : node.getSiblings()) {
            collectRuns(sibling, resolved, out, skippedOwnTimestamp);
        }
    }

    private static List<StyledRun> stripExternalTimestamp(List<StyledRun> runs) {
        if (runs.isEmpty()) {
            return runs;
        }

        StringBuilder full = new StringBuilder();
        for (StyledRun run : runs) {
            full.append(run.text());
        }
        String text = full.toString();

        // Preserve leading object placeholders (e.g. Chat Heads BEFORE_LINE PlayerSprite)
        // when checking for an external timestamp right after them.
        int scanStart = 0;
        while (scanStart < text.length()
                && (text.charAt(scanStart) == OBJECT_PLACEHOLDER || Character.isWhitespace(text.charAt(scanStart)))) {
            if (text.charAt(scanStart) == OBJECT_PLACEHOLDER) {
                scanStart++;
                while (scanStart < text.length() && Character.isWhitespace(text.charAt(scanStart))) {
                    scanStart++;
                }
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

    private static Component replaceFirstOwnTimestampHover(Component node, HoverEvent newHover) {
        if (!containsOwnTimestamp(node)) {
            return node;
        }
        boolean[] replaced = {false};
        return copyWithUpdatedTimestampHover(node, newHover, replaced);
    }

    private static boolean containsOwnTimestamp(Component node) {
        if (BeautifiedChatEvent.isOwnTimestampComponent(node)) {
            return true;
        }
        for (Component sibling : node.getSiblings()) {
            if (containsOwnTimestamp(sibling)) {
                return true;
            }
        }
        return false;
    }

    private static Component copyWithUpdatedTimestampHover(
            Component node, HoverEvent newHover, boolean[] replaced) {
        if (!replaced[0] && BeautifiedChatEvent.isOwnTimestampComponent(node)) {
            replaced[0] = true;
            return node.plainCopy().setStyle(node.getStyle().withHoverEvent(newHover));
        }
        if (node.getSiblings().isEmpty()) {
            return node;
        }
        MutableComponent copy = node.plainCopy().setStyle(node.getStyle());
        for (Component sibling : node.getSiblings()) {
            copy.append(replaced[0] ? sibling : copyWithUpdatedTimestampHover(sibling, newHover, replaced));
        }
        return copy;
    }

    private static MutableComponent parseLegacyStyledComponent(String line) {
        MutableComponent text = Component.empty();
        StringBuilder run = new StringBuilder(line.length());
        Style[] activeStyle = {null};
        StringDecomposer.iterateFormatted(line, Style.EMPTY, (index, style, codePoint) -> {
            if (activeStyle[0] != null && !activeStyle[0].equals(style)) {
                text.append(Component.literal(run.toString()).setStyle(activeStyle[0]));
                run.setLength(0);
            }
            activeStyle[0] = style;
            run.appendCodePoint(codePoint);
            return true;
        });
        if (!run.isEmpty() && activeStyle[0] != null) {
            text.append(Component.literal(run.toString()).setStyle(activeStyle[0]));
        }
        return text;
    }

    public record StyledRun(String text, Style style) {
    }

    public record Fingerprint(List<StyledRun> runs, GuiMessageSource source, GuiMessageTag tag) {
    }

    public record Analysis(Fingerprint fingerprint, boolean stackable) {
    }
}
