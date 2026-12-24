package com.euphony.better_client.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;
import java.util.function.ToIntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageStackerTest {
    private static final Instant T0 = Instant.parse("2026-12-23T15:30:00Z");

    private static final class Msg {
        final String label;

        Msg(String label) {
            this.label = label;
        }
    }

    @Test
    void consecutiveDuplicatesStackAndPreserveFirstSeenWhileUpdatingLastSeen() {
        MessageStacker<Msg, String> stacker = new MessageStacker<>();
        List<Msg> newestFirst = new ArrayList<>();

        Msg m1 = new Msg("a1");
        assertNull(stacker.recordIncoming(m1, "fp-a", true, null, T0, newestFirst, m -> false, 1, 300));
        newestFirst.addFirst(m1);

        Msg m2 = new Msg("a2");
        MessageStacker.MatchResult<Msg, String> match2 =
                stacker.recordIncoming(m2, "fp-a", true, null, T0.plusSeconds(10), newestFirst, m -> false, 1, 300);
        assertNotNull(match2);
        assertSame(m1, match2.replacedMessage());
        assertEquals(2, match2.entry().count());
        assertEquals(T0, match2.entry().firstSeen());
        assertEquals(T0.plusSeconds(10), match2.entry().lastSeen());
        newestFirst.remove(m1);
        newestFirst.addFirst(m2);

        Msg m3 = new Msg("a3");
        MessageStacker.MatchResult<Msg, String> match3 =
                stacker.recordIncoming(m3, "fp-a", true, null, T0.plusSeconds(25), newestFirst, m -> false, 1, 300);
        assertNotNull(match3);
        assertSame(m2, match3.replacedMessage());
        assertEquals(3, match3.entry().count());
        assertEquals(T0, match3.entry().firstSeen());
        assertEquals(T0.plusSeconds(25), match3.entry().lastSeen());
        assertEquals(3, stacker.getEntry(m3).count());
        assertNull(stacker.getEntry(m2));
    }

    @Test
    void lookbackWindowControlsNonConsecutiveMatching() {
        MessageStacker<Msg, String> stacker = new MessageStacker<>();
        List<Msg> newestFirst = new ArrayList<>();

        Msg a1 = new Msg("a1");
        stacker.recordIncoming(a1, "fp-a", true, null, T0, newestFirst, m -> false, 1, 300);
        newestFirst.addFirst(a1);

        Msg b1 = new Msg("b1");
        stacker.recordIncoming(b1, "fp-b", true, null, T0.plusSeconds(2), newestFirst, m -> false, 1, 300);
        newestFirst.addFirst(b1);

        // Window of 1 checks only b1 -> no match
        Msg a2 = new Msg("a2");
        assertNull(stacker.recordIncoming(a2, "fp-a", true, null, T0.plusSeconds(4), newestFirst, m -> false, 1, 300));
        newestFirst.addFirst(a2);

        // Window of 2 finds b1 behind a2
        Msg b2 = new Msg("b2");
        MessageStacker.MatchResult<Msg, String> match =
                stacker.recordIncoming(b2, "fp-b", true, null, T0.plusSeconds(6), newestFirst, m -> false, 2, 300);
        assertNotNull(match);
        assertSame(b1, match.replacedMessage());
        assertEquals(2, match.entry().count());
    }

    @Test
    void lookbackNeverCrossesHistoryBoundary() {
        MessageStacker<Msg, String> stacker = new MessageStacker<>();
        Msg restored = new Msg("restored");
        stacker.restoreEntry(restored, 2, T0.minusSeconds(30), T0.minusSeconds(10), null);
        List<Msg> newestFirst = new ArrayList<>(List.of(restored));
        Set<Msg> restoredSpan = Set.of(restored);

        Msg live = new Msg("live");
        assertNull(stacker.recordIncoming(live, "fp-a", true, null, T0, newestFirst, restoredSpan::contains, 10, 300));
    }

    @Test
    void slidingTimeWindowResetsOnEachRepeatAndZeroMeansUnlimited() {
        MessageStacker<Msg, String> stacker = new MessageStacker<>();
        List<Msg> newestFirst = new ArrayList<>();

        Msg m1 = new Msg("m1");
        stacker.recordIncoming(m1, "fp-a", true, null, T0, newestFirst, m -> false, 1, 60);
        newestFirst.addFirst(m1);

        // 40s after m1 -> stacks (sliding lastSeen becomes T0+40s)
        Msg m2 = new Msg("m2");
        MessageStacker.MatchResult<Msg, String> match2 =
                stacker.recordIncoming(m2, "fp-a", true, null, T0.plusSeconds(40), newestFirst, m -> false, 1, 60);
        assertNotNull(match2);
        assertEquals(2, match2.entry().count());
        newestFirst.remove(m1);
        newestFirst.addFirst(m2);

        // 35s after m2 (75s after m1) -> still stacks because sliding interval <= 60s
        Msg m3 = new Msg("m3");
        MessageStacker.MatchResult<Msg, String> match3 =
                stacker.recordIncoming(m3, "fp-a", true, null, T0.plusSeconds(75), newestFirst, m -> false, 1, 60);
        assertNotNull(match3);
        assertEquals(3, match3.entry().count());
        newestFirst.remove(m2);
        newestFirst.addFirst(m3);

        // 61s after m3 -> exceeds 60s limit, starts fresh
        Msg m4 = new Msg("m4");
        assertNull(stacker.recordIncoming(m4, "fp-a", true, null, T0.plusSeconds(136), newestFirst, m -> false, 1, 60));
        newestFirst.addFirst(m4);

        // 0 means unlimited -> stacks even hours later
        Msg m5 = new Msg("m5");
        MessageStacker.MatchResult<Msg, String> unlimited =
                stacker.recordIncoming(m5, "fp-a", true, null, T0.plusSeconds(10000), newestFirst, m -> false, 1, 0);
        assertNotNull(unlimited);
        assertEquals(2, unlimited.entry().count());
    }

    @Test
    void excludesBlankAndDecorativeDividersButKeepsNormalRepeatedPunctuation() {
        assertTrue(MessageStacker.isExcludedPlainText(null));
        assertTrue(MessageStacker.isExcludedPlainText(""));
        assertTrue(MessageStacker.isExcludedPlainText("   \t  "));
        assertTrue(MessageStacker.isExcludedPlainText("-----"));
        assertTrue(MessageStacker.isExcludedPlainText("=========="));
        assertTrue(MessageStacker.isExcludedPlainText("──────────"));
        assertTrue(MessageStacker.isExcludedPlainText("+--------+"));
        assertTrue(MessageStacker.isExcludedPlainText("=== --- ==="));

        assertFalse(MessageStacker.isExcludedPlainText("..."));
        assertFalse(MessageStacker.isExcludedPlainText("???"));
        assertFalse(MessageStacker.isExcludedPlainText("!!!"));
        assertFalse(MessageStacker.isExcludedPlainText("hi"));
        assertFalse(MessageStacker.isExcludedPlainText("-- warning --"));
    }

    @Test
    void stripsConservativeLeadingExternalTimestampsWithoutEatingNonTimestamps() {
        assertEquals("<Steve> hi", MessageStacker.stripLeadingTimestamp("[15:30:12] <Steve> hi"));
        assertEquals("<Steve> hi", MessageStacker.stripLeadingTimestamp("[15:30] <Steve> hi"));
        assertEquals("<Steve> hi", MessageStacker.stripLeadingTimestamp("[3:30 PM] <Steve> hi"));
        assertEquals("<Steve> hi", MessageStacker.stripLeadingTimestamp("[03:30:12 am] <Steve> hi"));
        assertEquals("<Steve> hi", MessageStacker.stripLeadingTimestamp("(15:30:12) <Steve> hi"));
        assertEquals("<Steve> hi", MessageStacker.stripLeadingTimestamp("<15:30:12> <Steve> hi"));
        assertEquals("Server saved", MessageStacker.stripLeadingTimestamp("15:30:12 Server saved"));
        assertEquals("Server saved", MessageStacker.stripLeadingTimestamp("[15:30:12] | Server saved"));

        // Non-timestamps or bare messages must remain untouched
        assertEquals("[1:2] score", MessageStacker.stripLeadingTimestamp("[1:2] score"));
        assertEquals("1:30 left", MessageStacker.stripLeadingTimestamp("1:30 left"));
        assertEquals("<Steve> hi", MessageStacker.stripLeadingTimestamp("<Steve> hi"));
        assertEquals("[15:30:12]", MessageStacker.stripLeadingTimestamp("[15:30:12]"));
    }

    @Test
    void formatsStackCounterTemplateWithPlaceholdersColorCodesAndFallback() {
        Instant first = Instant.parse("2026-12-23T15:30:01Z");
        Instant last = Instant.parse("2026-12-23T15:32:09Z");

        assertEquals(
                "\u00A77(x4)",
                MessageStacker.formatCounterLegacy(MessageStacker.DEFAULT_COUNTER_TEMPLATE, 4, first, last, ZoneOffset.UTC));
        assertEquals(
                "\u00A78[\u00A7e4x \u00A7715:30:01-15:32:09\u00A78]",
                MessageStacker.formatCounterLegacy("&8[&e{count}x &7{first_time}-{last_time}&8]", 4, first, last, ZoneOffset.UTC));
        assertEquals(
                "\u00A77(x2)",
                MessageStacker.formatCounterLegacy("   ", 2, first, last, ZoneOffset.UTC));
        assertEquals(
                "\u00A77(x2)",
                MessageStacker.formatCounterLegacy(null, 2, first, last, ZoneOffset.UTC));
    }

    @Test
    void tracksStackedSignaturesForServerDeletionsAndPrunesEvictedMessages() {
        MessageStacker<Msg, String> stacker = new MessageStacker<>();
        List<Msg> newestFirst = new ArrayList<>();

        Msg m1 = new Msg("m1");
        stacker.recordIncoming(m1, "fp-a", true, "sig-1", T0, newestFirst, m -> false, 1, 300);
        newestFirst.addFirst(m1);

        Msg m2 = new Msg("m2");
        stacker.recordIncoming(m2, "fp-a", true, "sig-2", T0.plusSeconds(5), newestFirst, m -> false, 1, 300);
        newestFirst.remove(m1);
        newestFirst.addFirst(m2);

        Msg m3 = new Msg("m3");
        stacker.recordIncoming(m3, "fp-a", true, "sig-3", T0.plusSeconds(10), newestFirst, m -> false, 1, 300);
        newestFirst.remove(m2);
        newestFirst.addFirst(m3);

        // Deleting an earlier stacked signature decrements count and keeps sig-3 as latest
        assertTrue(stacker.containsSignature(m3, "sig-1"));
        MessageStacker.DeletionResult<String> del1 = stacker.handleSignatureDeletion(m3, "sig-1");
        assertNotNull(del1);
        assertFalse(del1.deleteWholeEntry());
        assertEquals(2, del1.remainingEntry().count());
        assertEquals("sig-3", del1.replacementSignature());

        // Deleting the representative signature promotes sig-2
        MessageStacker.DeletionResult<String> del3 = stacker.handleSignatureDeletion(m3, "sig-3");
        assertNotNull(del3);
        assertFalse(del3.deleteWholeEntry());
        assertEquals(1, del3.remainingEntry().count());
        assertEquals("sig-2", del3.replacementSignature());

        // Transferring metadata to the replacement GuiMessage preserves remaining signature tracking
        Msg m3Replacement = new Msg("m3-replacement");
        stacker.replaceHandle(m3, m3Replacement);
        assertNull(stacker.getEntry(m3));
        assertEquals(1, stacker.getEntry(m3Replacement).count());

        // Deleting the last signature deletes the whole entry
        MessageStacker.DeletionResult<String> del2 = stacker.handleSignatureDeletion(m3Replacement, "sig-2");
        assertNotNull(del2);
        assertTrue(del2.deleteWholeEntry());
        assertNull(stacker.getEntry(m3Replacement));

        // Prune removes messages no longer present in allMessages
        Msg kept = new Msg("kept");
        Msg evicted = new Msg("evicted");
        stacker.restoreEntry(kept, 2, T0, T0.plusSeconds(5), null);
        stacker.restoreEntry(evicted, 3, T0, T0.plusSeconds(8), null);
        stacker.pruneMissing(List.of(kept));
        assertNotNull(stacker.getEntry(kept));
        assertNull(stacker.getEntry(evicted));
    }

    @Test
    void adjustsScrollPositionExactlyWhenRemovingBelowOrAboveViewport() {
        // Not scrolled -> stays 0
        assertEquals(0, MessageStacker.adjustScrollPos(0, 1, 1, 20, 10));
        // Scrolled at 1, removed 1 line below viewport, added 1 line -> stays 1
        assertEquals(1, MessageStacker.adjustScrollPos(1, 1, 1, 20, 10));
        // Scrolled at 1, removed 1 line below viewport, wrapped to 2 lines -> becomes 2
        assertEquals(2, MessageStacker.adjustScrollPos(1, 1, 2, 20, 10));
        // Scrolled at 2, removed 0 lines below viewport (match was above viewport), added 1 -> becomes 3
        assertEquals(3, MessageStacker.adjustScrollPos(2, 0, 1, 20, 10));
        // Clamped to max scroll (totalLines - linesPerPage)
        assertEquals(5, MessageStacker.adjustScrollPos(10, 0, 2, 15, 10));
    }

    @Test
    void formatsCompactTimeSpanForSameSecondSameDayCrossDayAndCrossYear() {
        Instant t1 = Instant.parse("2026-12-23T15:30:01Z");
        Instant t1SameSec = Instant.parse("2026-12-23T15:30:01.400Z");
        Instant t2SameDay = Instant.parse("2026-12-23T15:30:12Z");
        Instant t3NextDay = Instant.parse("2026-12-24T00:00:08Z");
        Instant t4NextYear = Instant.parse("2027-01-01T00:00:05Z");

        assertNull(MessageStacker.formatTimeSpan(null, t1, ZoneOffset.UTC));
        assertNull(MessageStacker.formatTimeSpan(Instant.EPOCH, t1, ZoneOffset.UTC));

        assertEquals(
                new MessageStacker.TimeSpanText("15:30:01", "2026/12/23"),
                MessageStacker.formatTimeSpan(t1, t1SameSec, ZoneOffset.UTC));
        assertEquals(
                new MessageStacker.TimeSpanText("15:30:01 - 15:30:12", "2026/12/23"),
                MessageStacker.formatTimeSpan(t1, t2SameDay, ZoneOffset.UTC));
        assertEquals(
                new MessageStacker.TimeSpanText("12/23 15:30:01 - 12/24 00:00:08", null),
                MessageStacker.formatTimeSpan(t1, t3NextDay, ZoneOffset.UTC));
        assertEquals(
                new MessageStacker.TimeSpanText("2026/12/23 15:30:01 - 2027/01/01 00:00:05", null),
                MessageStacker.formatTimeSpan(t1, t4NextYear, ZoneOffset.UTC));
    }

    private record WrappedLine(Msg parent, boolean endOfEntry) {
    }

    private static final class ShiftCountingArrayList<E> extends ArrayList<E> {
        private int removeOps;

        ShiftCountingArrayList(List<E> initial) {
            super(initial);
        }

        @Override
        public E remove(int index) {
            removeOps++;
            return super.remove(index);
        }

        @Override
        protected void removeRange(int fromIndex, int toIndex) {
            removeOps++;
            super.removeRange(fromIndex, toIndex);
        }

        int removeOps() {
            return removeOps;
        }
    }

    @Test
    void removesContiguousWrappedLinesAcrossPositionsAndCountsScrollViewportOffsets() {
        Msg leading = new Msg("leading");
        Msg middle = new Msg("middle");
        Msg trailing = new Msg("trailing");
        Msg missing = new Msg("missing");

        List<WrappedLine> initial = List.of(
                new WrappedLine(leading, true),
                new WrappedLine(middle, true),
                new WrappedLine(middle, false),
                new WrappedLine(middle, false),
                new WrappedLine(trailing, true),
                new WrappedLine(trailing, false));

        // Leading single-line removal: index [0, 1), scrollPos = 2 -> 1 below viewport
        ShiftCountingArrayList<WrappedLine> leadingCase = new ShiftCountingArrayList<>(initial);
        assertEquals(1, MessageStacker.removeContiguousLines(leadingCase, line -> line.parent() == leading, 2));
        assertEquals(1, leadingCase.removeOps());
        assertEquals(5, leadingCase.size());
        assertSame(middle, leadingCase.get(0).parent());

        // Missing target leaves list untouched and returns 0
        ShiftCountingArrayList<WrappedLine> missingCase = new ShiftCountingArrayList<>(initial);
        assertEquals(0, MessageStacker.removeContiguousLines(missingCase, line -> line.parent() == missing, 3));
        assertEquals(0, missingCase.removeOps());
        assertEquals(6, missingCase.size());

        // Middle multi-line removal straddling viewport boundary:
        // middle occupies indices [1, 4); scrollPos = 3 -> indices 1 and 2 are below viewport -> 2
        ShiftCountingArrayList<WrappedLine> middleCase = new ShiftCountingArrayList<>(initial);
        assertEquals(2, MessageStacker.removeContiguousLines(middleCase, line -> line.parent() == middle, 3));
        assertEquals(1, middleCase.removeOps(), "Multi-line removal must clear the contiguous range in a single shift");
        assertEquals(3, middleCase.size());
        assertSame(leading, middleCase.get(0).parent());
        assertSame(trailing, middleCase.get(1).parent());
        assertSame(trailing, middleCase.get(2).parent());

        // Trailing multi-line removal at true end of list:
        // trailing occupies indices [4, 6); scrollPos = 5 -> index 4 is below viewport, index 5 is at viewport -> 1
        ShiftCountingArrayList<WrappedLine> trailingCase = new ShiftCountingArrayList<>(initial);
        assertEquals(1, MessageStacker.removeContiguousLines(trailingCase, line -> line.parent() == trailing, 5));
        assertEquals(1, trailingCase.removeOps());
        assertEquals(4, trailingCase.size());
        assertSame(leading, trailingCase.get(0).parent());
        assertSame(middle, trailingCase.get(3).parent());
    }

    @Test
    void removesContiguousLinesWithEarlyExitWithoutScanningRemainderOfLargeHistory() {
        Msg target = new Msg("target");
        List<WrappedLine> initial = new ArrayList<>(4096);
        initial.add(new WrappedLine(new Msg("newest"), true));
        initial.add(new WrappedLine(target, true));
        initial.add(new WrappedLine(target, false));
        initial.add(new WrappedLine(target, false));
        for (int i = 0; i < 4092; i++) {
            initial.add(new WrappedLine(new Msg("older-" + i), true));
        }

        ShiftCountingArrayList<WrappedLine> lines = new ShiftCountingArrayList<>(initial);
        AtomicInteger checks = new AtomicInteger();
        int removedBelow = MessageStacker.removeContiguousLines(
                lines,
                line -> {
                    checks.incrementAndGet();
                    return line.parent() == target;
                },
                3);

        // target occupied indices [1, 4), so indices 1 and 2 are < scrollPos 3
        assertEquals(2, removedBelow);
        assertEquals(4093, lines.size());
        assertEquals(1, lines.removeOps());
        // Must inspect only index 0 (non-match), indices 1..3 (matches), and index 4 (first non-match after block)
        assertEquals(5, checks.get());
    }

    @Test
    void removesIndexedEntryWrappedLinesInBulkAndCountsScrollViewportOffsets() {
        Msg entry0 = new Msg("entry-0");
        Msg entry1 = new Msg("entry-1");
        Msg entry2 = new Msg("entry-2");

        // Newest-first wrapped layout: each entry starts with endOfEntry=true followed by continuation lines (false)
        List<WrappedLine> initial = List.of(
                new WrappedLine(entry0, true),
                new WrappedLine(entry1, true),
                new WrappedLine(entry1, false),
                new WrappedLine(entry1, false),
                new WrappedLine(entry2, true),
                new WrappedLine(entry2, false));

        // Negative or out-of-range index leaves list untouched
        ShiftCountingArrayList<WrappedLine> untouched = new ShiftCountingArrayList<>(initial);
        assertEquals(0, MessageStacker.removeEntryLinesByIndex(untouched, -1, WrappedLine::endOfEntry, 4));
        assertEquals(0, MessageStacker.removeEntryLinesByIndex(untouched, 3, WrappedLine::endOfEntry, 4));
        assertEquals(0, untouched.removeOps());
        assertEquals(6, untouched.size());

        // Leading single-line entry (index 0 -> lines [0, 1)), scrollPos = 1 -> 1 below viewport
        ShiftCountingArrayList<WrappedLine> leadingCase = new ShiftCountingArrayList<>(initial);
        assertEquals(1, MessageStacker.removeEntryLinesByIndex(leadingCase, 0, WrappedLine::endOfEntry, 1));
        assertEquals(1, leadingCase.removeOps());
        assertEquals(5, leadingCase.size());
        assertSame(entry1, leadingCase.get(0).parent());

        // Middle multi-line entry (index 1 -> lines [1, 4)), scrollPos = 3 -> lines 1 and 2 below viewport
        ShiftCountingArrayList<WrappedLine> middleCase = new ShiftCountingArrayList<>(initial);
        assertEquals(2, MessageStacker.removeEntryLinesByIndex(middleCase, 1, WrappedLine::endOfEntry, 3));
        assertEquals(1, middleCase.removeOps(), "Multi-line indexed removal must use a single bulk shift");
        assertEquals(3, middleCase.size());
        assertSame(entry0, middleCase.get(0).parent());
        assertSame(entry2, middleCase.get(1).parent());
        assertSame(entry2, middleCase.get(2).parent());

        // Trailing multi-line entry at true end of list (index 2 -> lines [4, 6)),
        // scrollPos = 5 -> line 4 below viewport, line 5 at viewport -> 1; preceding entries stay intact
        ShiftCountingArrayList<WrappedLine> trailingCase = new ShiftCountingArrayList<>(initial);
        assertEquals(1, MessageStacker.removeEntryLinesByIndex(trailingCase, 2, WrappedLine::endOfEntry, 5));
        assertEquals(1, trailingCase.removeOps());
        assertEquals(4, trailingCase.size());
        assertSame(entry0, trailingCase.get(0).parent());
        assertSame(entry1, trailingCase.get(1).parent());
        assertSame(entry1, trailingCase.get(3).parent());
    }

    @Test
    void handlesNullEmptyAndScrollAboveViewportSafelyWhenRemovingWrappedLines() {
        Msg target = new Msg("target");
        List<WrappedLine> withNull = new ArrayList<>();
        withNull.add(null);
        withNull.add(new WrappedLine(new Msg("newest"), true));
        withNull.add(new WrappedLine(target, true));
        withNull.add(new WrappedLine(target, false));

        assertEquals(0, MessageStacker.removeContiguousLines(null, line -> true, 5));
        assertEquals(0, MessageStacker.removeContiguousLines(List.of(), line -> true, 5));
        assertEquals(0, MessageStacker.removeContiguousLines(withNull, null, 5));
        assertEquals(0, MessageStacker.removeEntryLinesByIndex(null, 0, WrappedLine::endOfEntry, 5));
        assertEquals(0, MessageStacker.removeEntryLinesByIndex(List.of(), 0, WrappedLine::endOfEntry, 5));
        assertEquals(0, MessageStacker.removeEntryLinesByIndex(withNull, 0, null, 5));

        // target occupies indices [2, 4); scrollPos = 2 means target is completely at/above viewport -> 0 below
        assertEquals(0, MessageStacker.removeContiguousLines(withNull, line -> line.parent() == target, 2));
        assertEquals(2, withNull.size());

        // Remaining valid entry at index 1 (null at index 0 is skipped)
        assertEquals(0, MessageStacker.removeEntryLinesByIndex(withNull, 0, WrappedLine::endOfEntry, -1));
        assertEquals(1, withNull.size());
        assertNull(withNull.get(0));
    }

    @Test
    void earlyExitBulkClearOutperformsLegacyWrappedLineRemovalInLargeHistories(TestReporter reporter) {
        Msg singleTarget = new Msg("single-target");
        verifyWrappedRemovalPerf(
                reporter,
                "singleLine4096",
                4096,
                singleTarget,
                1,
                8000,
                list -> legacyRemoveContiguous(list, singleTarget, 10),
                list -> MessageStacker.removeContiguousLines(list, line -> line.parent() == singleTarget, 10));

        Msg multiTarget = new Msg("multi-target");
        verifyWrappedRemovalPerf(
                reporter,
                "multiLine4096",
                4096,
                multiTarget,
                3,
                8000,
                list -> legacyRemoveContiguous(list, multiTarget, 10),
                list -> MessageStacker.removeContiguousLines(list, line -> line.parent() == multiTarget, 10));

        Msg indexedTarget = new Msg("indexed-target");
        verifyWrappedRemovalPerf(
                reporter,
                "indexedMultiLine4096",
                4096,
                indexedTarget,
                4,
                8000,
                list -> legacyRemoveEntryByIndex(list, 0, 10),
                list -> MessageStacker.removeEntryLinesByIndex(list, 0, WrappedLine::endOfEntry, 10));
    }

    private static void verifyWrappedRemovalPerf(
            TestReporter reporter,
            String label,
            int totalLines,
            Msg target,
            int targetLines,
            int iterations,
            ToIntFunction<List<WrappedLine>> legacyRemover,
            ToIntFunction<List<WrappedLine>> optimizedRemover) {
        List<WrappedLine> insertedBlock = new ArrayList<>(targetLines);
        for (int i = 0; i < targetLines; i++) {
            insertedBlock.add(new WrappedLine(target, i == 0));
        }
        ArrayList<WrappedLine> list = buildWrappedHistory(totalLines, insertedBlock);

        // Warmup both implementations
        long warmupSink = 0L;
        for (int i = 0; i < 1500; i++) {
            warmupSink += legacyRemover.applyAsInt(list);
            list.addAll(0, insertedBlock);
            warmupSink += optimizedRemover.applyAsInt(list);
            list.addAll(0, insertedBlock);
        }
        assertTrue(warmupSink > 0L);

        int rounds = 7;
        long[] legacyTimes = new long[rounds];
        long[] optimizedTimes = new long[rounds];
        long legacyChecksum = 0L;
        long optimizedChecksum = 0L;

        for (int r = 0; r < rounds; r++) {
            if ((r & 1) == 0) {
                legacyChecksum += recordElapsedNanos(
                        legacyTimes, r, () -> runRemovalBenchmark(list, insertedBlock, iterations, legacyRemover));
                optimizedChecksum += recordElapsedNanos(
                        optimizedTimes, r, () -> runRemovalBenchmark(list, insertedBlock, iterations, optimizedRemover));
            } else {
                optimizedChecksum += recordElapsedNanos(
                        optimizedTimes, r, () -> runRemovalBenchmark(list, insertedBlock, iterations, optimizedRemover));
                legacyChecksum += recordElapsedNanos(
                        legacyTimes, r, () -> runRemovalBenchmark(list, insertedBlock, iterations, legacyRemover));
            }
        }
        assertEquals(legacyChecksum, optimizedChecksum);

        long legacyMedian = median(legacyTimes);
        long optimizedMedian = median(optimizedTimes);
        double reduction = 1.0 - ((double) optimizedMedian / (double) legacyMedian);
        reporter.publishEntry(
                "wrappedLineRemovalPerf-" + label,
                String.format(
                        "legacyMedianMs=%.2f optimizedMedianMs=%.2f speedup=%.2fx reduction=%.1f%%",
                        legacyMedian / 1_000_000.0,
                        optimizedMedian / 1_000_000.0,
                        (double) legacyMedian / (double) optimizedMedian,
                        reduction * 100.0));
        assertTrue(
                reduction >= 0.10,
                String.format(
                        "Expected >=10%% speedup for %s, got %.1f%% (legacy=%dns, optimized=%dns)",
                        label, reduction * 100.0, legacyMedian, optimizedMedian));
    }

    private static ArrayList<WrappedLine> buildWrappedHistory(int totalLines, List<WrappedLine> leadingBlock) {
        ArrayList<WrappedLine> list = new ArrayList<>(totalLines + leadingBlock.size());
        list.addAll(leadingBlock);
        for (int i = leadingBlock.size(); i < totalLines; i++) {
            list.add(new WrappedLine(new Msg("older-" + i), true));
        }
        return list;
    }

    private static long runRemovalBenchmark(
            ArrayList<WrappedLine> list,
            List<WrappedLine> insertedBlock,
            int iterations,
            ToIntFunction<List<WrappedLine>> remover) {
        long sum = 0L;
        for (int i = 0; i < iterations; i++) {
            sum += remover.applyAsInt(list);
            list.addAll(0, insertedBlock);
        }
        return sum;
    }

    private static int legacyRemoveContiguous(List<WrappedLine> list, Msg target, int oldScrollPos) {
        int removedBelowViewport = 0;
        int originalIndex = 0;
        Iterator<WrappedLine> iterator = list.iterator();
        while (iterator.hasNext()) {
            WrappedLine line = iterator.next();
            if (line.parent() == target) {
                if (originalIndex < oldScrollPos) {
                    removedBelowViewport++;
                }
                iterator.remove();
            }
            originalIndex++;
        }
        return removedBelowViewport;
    }

    private static int legacyRemoveEntryByIndex(List<WrappedLine> list, int targetMessageIndex, int oldScrollPos) {
        if (targetMessageIndex < 0) {
            return 0;
        }
        int seenEntries = -1;
        int startIndex = -1;
        for (int i = 0; i < list.size(); i++) {
            WrappedLine line = list.get(i);
            if (line != null && line.endOfEntry()) {
                seenEntries++;
                if (seenEntries == targetMessageIndex) {
                    startIndex = i;
                    break;
                }
            }
        }
        if (startIndex < 0) {
            return 0;
        }
        int removedBelowViewport = 0;
        int originalIndex = startIndex;
        do {
            if (originalIndex < oldScrollPos) {
                removedBelowViewport++;
            }
            list.remove(startIndex);
            originalIndex++;
        } while (startIndex < list.size() && !list.get(startIndex).endOfEntry());
        return removedBelowViewport;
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
}
