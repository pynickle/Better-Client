package com.euphony.better_client.service;

import com.euphony.better_client.utils.FormatUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tracks side metadata for message stacking without mutating the underlying chat messages.
 *
 * @param <M> Chat message handle type, matched by object identity.
 * @param <S> Message signature type tracked for server deletions.
 */
public final class MessageStacker<M, S> {
    public static final String DEFAULT_COUNTER_TEMPLATE = "&7(x{count})";
    public static final int DEFAULT_LOOKBACK_WINDOW = 1;
    public static final int MAX_LOOKBACK_WINDOW = 100;
    public static final int DEFAULT_TIME_WINDOW_SECONDS = 300;
    public static final int MAX_TIME_WINDOW_SECONDS = 86400;

    private static final DateTimeFormatter SHORT_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT);
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.ROOT);
    private static final DateTimeFormatter MONTH_DAY_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("MM/dd HH:mm:ss", Locale.ROOT);
    private static final DateTimeFormatter FULL_DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss", Locale.ROOT);

    // Conservative leading clock pattern covering common client timestamp mods and server plugins:
    // bracketed ([15:30:12], [15:30], [3:30 PM], (15:30:12), <15:30:12>) or bare HH:mm:ss with trailing whitespace.
    private static final String CLOCK_24_OR_12 =
            "(?:(?:[01]?\\d|2[0-3]):[0-5]\\d(?::[0-5]\\d(?:\\.\\d{1,3})?)?(?:\\s*[AaPp][Mm])?)";
    private static final String CLOCK_WITH_SECONDS =
            "(?:(?:[01]?\\d|2[0-3]):[0-5]\\d:[0-5]\\d(?:\\.\\d{1,3})?(?:\\s*[AaPp][Mm])?)";
    private static final Pattern LEADING_TIMESTAMP_PATTERN = Pattern.compile(
            "^\\s*(?:"
                    + "\\[" + CLOCK_24_OR_12 + "\\]"
                    + "|\\(" + CLOCK_24_OR_12 + "\\)"
                    + "|<" + CLOCK_24_OR_12 + ">"
                    + "|" + CLOCK_WITH_SECONDS
                    + ")(?:\\s*[|\\-:]\\s+|\\s+)");

    private static final Pattern LEGACY_COLOR_PATTERN = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final String DIVIDER_CHARS = "-=_*~+|#•·─━═┄┅┈┉▬▀▄█░▒▓┌┐└┘├┤┬┴┼╔╗╚╝╠╣╦╩╬║│┃┠┨";

    private final IdentityHashMap<M, TrackedMessage<S>> entries = new IdentityHashMap<>();

    public MatchResult<M, S> recordIncoming(
            M incoming,
            Object fingerprint,
            boolean stackable,
            S signature,
            Instant now,
            List<M> existingNewestFirst,
            Predicate<M> isInRestoredSpan,
            int lookbackWindow,
            int maxTimeWindowSeconds) {
        Objects.requireNonNull(incoming, "incoming");
        Instant timestamp = now == null ? Instant.EPOCH : now;
        if (!stackable || fingerprint == null) {
            entries.put(
                    incoming,
                    new TrackedMessage<>(
                            null, new StackEntry<>(1, timestamp, timestamp, singleSignature(signature)), false));
            return null;
        }

        int limit = Math.min(Math.max(1, lookbackWindow), existingNewestFirst == null ? 0 : existingNewestFirst.size());
        for (int i = 0; i < limit; i++) {
            M candidate = existingNewestFirst.get(i);
            if (candidate == null) {
                continue;
            }
            if (isInRestoredSpan != null && isInRestoredSpan.test(candidate)) {
                break;
            }

            TrackedMessage<S> tracked = entries.get(candidate);
            if (tracked == null || !tracked.stackable()) {
                continue;
            }
            if (isOutsideTimeWindow(tracked.entry().lastSeen(), timestamp, maxTimeWindowSeconds)) {
                continue;
            }
            if (Objects.equals(tracked.fingerprint(), fingerprint)) {
                StackEntry<S> previous = tracked.entry();
                int nextCount = previous.count() == Integer.MAX_VALUE ? Integer.MAX_VALUE : previous.count() + 1;
                StackEntry<S> updated = new StackEntry<>(
                        nextCount,
                        previous.firstSeen(),
                        timestamp,
                        appendSignature(previous.signatures(), signature));
                entries.remove(candidate);
                entries.put(incoming, new TrackedMessage<>(fingerprint, updated, true));
                return new MatchResult<>(candidate, updated);
            }
        }

        entries.put(
                incoming,
                new TrackedMessage<>(
                        fingerprint, new StackEntry<>(1, timestamp, timestamp, singleSignature(signature)), true));
        return null;
    }

    public void restoreEntry(M message, int count, Instant firstSeen, Instant lastSeen, S signature) {
        if (message == null) {
            return;
        }
        int normalizedCount = Math.max(1, count);
        Instant first = firstSeen == null ? Instant.EPOCH : firstSeen;
        Instant last = lastSeen == null ? first : lastSeen;
        entries.put(
                message,
                new TrackedMessage<>(
                        null, new StackEntry<>(normalizedCount, first, last, singleSignature(signature)), false));
    }

    public void restoreEntry(M message, StackEntry<S> entry) {
        if (message == null || entry == null) {
            return;
        }
        entries.put(message, new TrackedMessage<>(null, entry, false));
    }

    public StackEntry<S> getEntry(M message) {
        TrackedMessage<S> tracked = message == null ? null : entries.get(message);
        return tracked == null ? null : tracked.entry();
    }

    public boolean containsSignature(M message, S signature) {
        if (message == null || signature == null) {
            return false;
        }
        TrackedMessage<S> tracked = entries.get(message);
        return tracked != null && tracked.entry().signatures().contains(signature);
    }

    public DeletionResult<S> handleSignatureDeletion(M message, S deletedSignature) {
        if (message == null || deletedSignature == null) {
            return null;
        }
        TrackedMessage<S> tracked = entries.get(message);
        if (tracked == null) {
            return null;
        }
        StackEntry<S> current = tracked.entry();
        List<S> remainingSignatures = new ArrayList<>(current.signatures());
        boolean removed = remainingSignatures.remove(deletedSignature);
        if (!removed) {
            return null;
        }

        int nextCount = current.count() - 1;
        if (nextCount <= 0) {
            entries.remove(message);
            return new DeletionResult<>(true, null, null);
        }

        List<S> immutableSignatures = List.copyOf(remainingSignatures);
        S replacementSignature = immutableSignatures.isEmpty() ? null : immutableSignatures.getLast();
        StackEntry<S> updated = new StackEntry<>(nextCount, current.firstSeen(), current.lastSeen(), immutableSignatures);
        entries.put(message, new TrackedMessage<>(tracked.fingerprint(), updated, tracked.stackable()));
        return new DeletionResult<>(false, updated, replacementSignature);
    }

    public void replaceHandle(M oldMessage, M newMessage) {
        if (oldMessage == null || newMessage == null || oldMessage == newMessage) {
            return;
        }
        TrackedMessage<S> tracked = entries.remove(oldMessage);
        if (tracked != null) {
            entries.put(newMessage, tracked);
        }
    }

    public void clear() {
        entries.clear();
    }

    public int size() {
        return entries.size();
    }

    public void pruneMissing(Collection<M> presentMessages) {
        if (entries.isEmpty()) {
            return;
        }
        if (presentMessages == null || presentMessages.isEmpty()) {
            entries.clear();
            return;
        }
        Set<M> present = Collections.newSetFromMap(new IdentityHashMap<>(presentMessages.size()));
        present.addAll(presentMessages);
        entries.keySet().removeIf(message -> !present.contains(message));
    }

    public static boolean isExcludedPlainText(String text) {
        if (text == null || text.isBlank()) {
            return true;
        }
        int nonWhitespaceCount = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.isWhitespace(ch)) {
                continue;
            }
            nonWhitespaceCount++;
            if (DIVIDER_CHARS.indexOf(ch) < 0) {
                return false;
            }
        }
        return nonWhitespaceCount >= 3;
    }

    public static int leadingTimestampLength(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        Matcher matcher = LEADING_TIMESTAMP_PATTERN.matcher(text);
        if (!matcher.find()) {
            return 0;
        }
        int end = matcher.end();
        if (end >= text.length() || text.substring(end).isBlank()) {
            return 0;
        }
        return end;
    }

    public static String stripLeadingTimestamp(String text) {
        int prefixLength = leadingTimestampLength(text);
        return prefixLength > 0 ? text.substring(prefixLength) : text;
    }

    public static String formatCounterLegacy(
            String template, int count, Instant firstSeen, Instant lastSeen, ZoneId zone) {
        String effectiveTemplate = (template == null || template.isBlank()) ? DEFAULT_COUNTER_TEMPLATE : template;
        ZoneId effectiveZone = zone == null ? ZoneId.systemDefault() : zone;
        Instant effectiveFirst = firstSeen == null ? Instant.EPOCH : firstSeen;
        Instant effectiveLast = lastSeen == null ? effectiveFirst : lastSeen;

        String formatted = FormatUtils.format(
                effectiveTemplate,
                Map.of(
                        "count", Math.max(1, count),
                        "first_time", SHORT_TIME_FORMATTER.format(effectiveFirst.atZone(effectiveZone)),
                        "last_time", SHORT_TIME_FORMATTER.format(effectiveLast.atZone(effectiveZone))));
        return LEGACY_COLOR_PATTERN.matcher(formatted).replaceAll("\u00A7$1");
    }

    public static TimeSpanText formatTimeSpan(Instant firstSeen, Instant lastSeen, ZoneId zone) {
        if (firstSeen == null || Instant.EPOCH.equals(firstSeen)) {
            return null;
        }
        ZoneId effectiveZone = zone == null ? ZoneId.systemDefault() : zone;
        Instant effectiveLast = lastSeen == null || Instant.EPOCH.equals(lastSeen) ? firstSeen : lastSeen;
        ZonedDateTime first = firstSeen.atZone(effectiveZone);
        ZonedDateTime last = effectiveLast.atZone(effectiveZone);

        if (first.toLocalDate().equals(last.toLocalDate())) {
            String firstText = SHORT_TIME_FORMATTER.format(first);
            String lastText = SHORT_TIME_FORMATTER.format(last);
            String range = firstText.equals(lastText) ? firstText : firstText + " - " + lastText;
            return new TimeSpanText(range, DATE_FORMATTER.format(first));
        }
        if (first.getYear() == last.getYear()) {
            return new TimeSpanText(
                    MONTH_DAY_TIME_FORMATTER.format(first) + " - " + MONTH_DAY_TIME_FORMATTER.format(last), null);
        }
        return new TimeSpanText(
                FULL_DATE_TIME_FORMATTER.format(first) + " - " + FULL_DATE_TIME_FORMATTER.format(last), null);
    }

    public static int adjustScrollPos(
            int oldScrollPos, int removedBelowViewport, int addedLines, int totalLines, int linesPerPage) {
        if (oldScrollPos <= 0) {
            return 0;
        }
        int maxScroll = Math.max(0, totalLines - Math.max(0, linesPerPage));
        int target = oldScrollPos - Math.max(0, removedBelowViewport) + Math.max(0, addedLines);
        return Math.clamp(target, 0, maxScroll);
    }

    /**
     * Removes the first contiguous block of wrapped lines matching {@code belongsToTarget},
     * stopping as soon as the block ends, and returns how many removed lines were below
     * {@code oldScrollPos}.
     */
    public static <L> int removeContiguousLines(
            List<L> lines, Predicate<? super L> belongsToTarget, int oldScrollPos) {
        if (lines == null || lines.isEmpty() || belongsToTarget == null) {
            return 0;
        }
        int size = lines.size();
        int start = -1;
        for (int i = 0; i < size; i++) {
            L line = lines.get(i);
            if (line != null && belongsToTarget.test(line)) {
                start = i;
                break;
            }
        }
        if (start < 0) {
            return 0;
        }
        int end = start + 1;
        while (end < size) {
            L line = lines.get(end);
            if (line == null || !belongsToTarget.test(line)) {
                break;
            }
            end++;
        }
        return removeLineRange(lines, start, end, oldScrollPos);
    }

    /**
     * Removes the wrapped lines belonging to the {@code targetEntryIndex}-th newest message entry
     * (where each entry's newest-first leading line satisfies {@code isEntryStart}), clearing the
     * contiguous block in a single list operation, and returns how many removed lines were below
     * {@code oldScrollPos}.
     */
    public static <L> int removeEntryLinesByIndex(
            List<L> lines, int targetEntryIndex, Predicate<? super L> isEntryStart, int oldScrollPos) {
        if (lines == null || lines.isEmpty() || targetEntryIndex < 0 || isEntryStart == null) {
            return 0;
        }
        int size = lines.size();
        int seenEntries = -1;
        int start = -1;
        for (int i = 0; i < size; i++) {
            L line = lines.get(i);
            if (line != null && isEntryStart.test(line)) {
                seenEntries++;
                if (seenEntries == targetEntryIndex) {
                    start = i;
                    break;
                }
            }
        }
        if (start < 0) {
            return 0;
        }
        int end = start + 1;
        while (end < size) {
            L line = lines.get(end);
            if (line != null && isEntryStart.test(line)) {
                break;
            }
            end++;
        }
        return removeLineRange(lines, start, end, oldScrollPos);
    }

    private static int removeLineRange(List<?> lines, int start, int end, int oldScrollPos) {
        int removedBelowViewport = Math.max(0, Math.min(end, oldScrollPos) - start);
        if (end - start == 1) {
            lines.remove(start);
        } else {
            lines.subList(start, end).clear();
        }
        return removedBelowViewport;
    }

    private static boolean isOutsideTimeWindow(Instant lastSeen, Instant now, int maxTimeWindowSeconds) {
        if (maxTimeWindowSeconds <= 0 || lastSeen == null || now == null) {
            return false;
        }
        if (now.isBefore(lastSeen)) {
            return false;
        }
        return Duration.between(lastSeen, now).compareTo(Duration.ofSeconds(maxTimeWindowSeconds)) > 0;
    }

    private static <S> List<S> singleSignature(S signature) {
        return signature == null ? List.of() : List.of(signature);
    }

    private static <S> List<S> appendSignature(List<S> existing, S signature) {
        if (signature == null) {
            return existing;
        }
        List<S> combined = new ArrayList<>(existing.size() + 1);
        combined.addAll(existing);
        combined.add(signature);
        return List.copyOf(combined);
    }

    private record TrackedMessage<S>(Object fingerprint, StackEntry<S> entry, boolean stackable) {
    }

    public record StackEntry<S>(int count, Instant firstSeen, Instant lastSeen, List<S> signatures) {
    }

    public record MatchResult<M, S>(M replacedMessage, StackEntry<S> entry) {
    }

    public record DeletionResult<S>(boolean deleteWholeEntry, StackEntry<S> remainingEntry, S replacementSignature) {
    }

    public record TimeSpanText(String range, String sharedDate) {
    }
}
