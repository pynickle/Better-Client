package com.euphony.better_client.service;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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
}
