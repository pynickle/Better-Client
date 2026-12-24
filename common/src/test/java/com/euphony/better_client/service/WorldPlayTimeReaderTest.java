package com.euphony.better_client.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.io.TempDir;

import java.io.FilterReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.function.LongSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldPlayTimeReaderTest {
    @Test
    void extractsPlayTimeFromCustomStatsSkippingUnrelatedCategories() {
        String json = """
                {
                  "stats": {
                    "minecraft:mined": {
                      "minecraft:stone": 420,
                      "minecraft:deepslate": 128
                    },
                    "minecraft:used": {
                      "minecraft:diamond_pickaxe": 99
                    },
                    "minecraft:custom": {
                      "minecraft:walk_one_cm": 54321,
                      "minecraft:play_time": 123456,
                      "minecraft:jump": 77
                    },
                    "minecraft:killed": {
                      "minecraft:zombie": 15
                    }
                  },
                  "DataVersion": 4671
                }
                """;

        assertEquals(123_456L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(json)));
    }

    @Test
    void exitsEarlyWithoutReadingTrailingStats() {
        StringBuilder json = new StringBuilder();
        json.append("{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":42000");
        for (int i = 0; i < 400; i++) {
            json.append(",\"minecraft:custom_stat_").append(i).append("\":").append(i);
        }
        json.append("},");
        appendTrailingMinedCategory(json, 3_000);
        json.append("},\"DataVersion\":4671}");

        String payload = json.toString();
        assertTrue(payload.length() > 100_000, "Test payload should exceed 100 KB");

        CountingReader reader = new CountingReader(new StringReader(payload));
        assertEquals(42_000L, WorldPlayTimeReader.readPlayTimeTicks(reader));
        assertTrue(
                reader.charsRead() <= 4_096,
                "Expected early exit well before reading trailing stats, read "
                        + reader.charsRead()
                        + " of "
                        + payload.length()
                        + " chars");
    }

    @Test
    void exitsEarlyWhenCustomSectionLacksPlayTime() {
        StringBuilder json = new StringBuilder();
        json.append("{\"stats\":{\"minecraft:custom\":{\"minecraft:jump\":10},");
        appendTrailingMinedCategory(json, 3_000);
        json.append("},\"DataVersion\":4671}");

        String payload = json.toString();
        CountingReader reader = new CountingReader(new StringReader(payload));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(reader));
        assertTrue(
                reader.charsRead() <= 4_096,
                "Expected early exit after finishing minecraft:custom, read " + reader.charsRead() + " chars");
    }

    @Test
    void returnsZeroWhenSectionsOrPlayTimeAreMissing() {
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks((Reader) null));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("null")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("[1, 2, 3]")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("{}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("{\"DataVersion\":4671}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("{\"stats\":null}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("{\"stats\":[]}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("{\"stats\":{\"minecraft:mined\":{\"minecraft:stone\":5}}}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("{\"stats\":{\"minecraft:custom\":null}}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("{\"stats\":{\"minecraft:custom\":[]}}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("{\"stats\":{\"minecraft:custom\":{\"minecraft:jump\":12}}}")));
    }

    @Test
    void handlesNegativeZeroStringAndNonNumericPlayTimeValues() {
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":-500}}}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":0}}}")));
        assertEquals(9_876L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":\"9876\"}}}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":\"not_a_number\"}}}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":\"123.0\"}}}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":null}}}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":true}}}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":{}}}}")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":[]}}}")));
    }

    @Test
    void returnsZeroForMalformedOrTruncatedJson() {
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("{not valid json")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader("{\"stats\":{\"minecraft:custom\":")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":")));
        assertEquals(0L, WorldPlayTimeReader.readPlayTimeTicks(new StringReader(
                "{\"stats\":{\"minecraft:mined\":{\"minecraft:stone\":1,},\"minecraft:custom\":{\"minecraft:play_time\":100}}}")));
    }

    @Test
    void sumsMultiplePlayerStatsFilesAndIgnoresNonJsonEntries(@TempDir Path statsDir) throws IOException {
        Files.writeString(
                statsDir.resolve("player-a.json"),
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":12000}}}",
                StandardCharsets.UTF_8);
        Files.writeString(
                statsDir.resolve("player-b.json"),
                "{\"stats\":{\"minecraft:mined\":{\"minecraft:dirt\":5},\"minecraft:custom\":{\"minecraft:play_time\":34000}}}",
                StandardCharsets.UTF_8);
        Files.writeString(
                statsDir.resolve("notes.txt"),
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":99999}}}",
                StandardCharsets.UTF_8);
        Files.writeString(
                statsDir.resolve("UPPERCASE.JSON"),
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":88888}}}",
                StandardCharsets.UTF_8);
        Files.createDirectory(statsDir.resolve("nested.json"));

        assertEquals(46_000, WorldPlayTimeReader.readTotalPlayTimeTicks(statsDir));
    }

    @Test
    void isolatesMalformedAndTruncatedFilesWhenSummingDirectory(@TempDir Path statsDir) throws IOException {
        Files.writeString(
                statsDir.resolve("broken.json"),
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":",
                StandardCharsets.UTF_8);
        Files.writeString(
                statsDir.resolve("garbage.json"),
                "not json at all",
                StandardCharsets.UTF_8);
        Files.writeString(
                statsDir.resolve("negative.json"),
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":-900}}}",
                StandardCharsets.UTF_8);
        Files.write(
                statsDir.resolve("invalid-utf8.json"),
                new byte[] {'{', (byte) 0xFF, (byte) 0xFE, '}'});
        Files.writeString(
                statsDir.resolve("valid.json"),
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":7500}}}",
                StandardCharsets.UTF_8);

        assertEquals(7_500, WorldPlayTimeReader.readTotalPlayTimeTicks(statsDir));
    }

    @Test
    void returnsZeroForMissingOrFileStatsPath(@TempDir Path tempDir) throws IOException {
        assertEquals(0, WorldPlayTimeReader.readTotalPlayTimeTicks(null));
        assertEquals(0, WorldPlayTimeReader.readTotalPlayTimeTicks(tempDir.resolve("missing")));

        Path regularFile = tempDir.resolve("not-a-dir.json");
        Files.writeString(regularFile, "{}", StandardCharsets.UTF_8);
        assertEquals(0, WorldPlayTimeReader.readTotalPlayTimeTicks(regularFile));
    }

    @Test
    void clampsTotalPlayTimeToIntegerMaxValue(@TempDir Path statsDir) throws IOException {
        Path intOverflowDir = Files.createDirectory(statsDir.resolve("int-overflow"));
        Files.writeString(
                intOverflowDir.resolve("player-a.json"),
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":1500000000}}}",
                StandardCharsets.UTF_8);
        Files.writeString(
                intOverflowDir.resolve("player-b.json"),
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":1500000000}}}",
                StandardCharsets.UTF_8);
        assertEquals(Integer.MAX_VALUE, WorldPlayTimeReader.readTotalPlayTimeTicks(intOverflowDir));

        Path longOverflowDir = Files.createDirectory(statsDir.resolve("long-overflow"));
        Files.writeString(
                longOverflowDir.resolve("player-1.json"),
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":" + Long.MAX_VALUE + "}}}",
                StandardCharsets.UTF_8);
        Files.writeString(
                longOverflowDir.resolve("player-2.json"),
                "{\"stats\":{\"minecraft:custom\":{\"minecraft:play_time\":" + Long.MAX_VALUE + "}}}",
                StandardCharsets.UTF_8);
        assertEquals(Integer.MAX_VALUE, WorldPlayTimeReader.readTotalPlayTimeTicks(longOverflowDir));
    }

    @Test
    void streamingExtractionOutperformsDomParsingByAtLeastTenPercent(TestReporter reporter) {
        String realisticStats = buildRealisticStatsJson(7, 250, true);
        String worstCaseStats = buildRealisticStatsJson(7, 250, false);
        assertTrue(realisticStats.length() > 50_000, "Realistic fixture should be multi-kilobyte");

        final int warmupIterations = 150;
        final int measuredIterations = 400;
        final int rounds = 5;

        long sink = 0L;
        for (int i = 0; i < warmupIterations; i++) {
            sink += parseWithLegacyDom(realisticStats);
            sink += WorldPlayTimeReader.readPlayTimeTicks(new StringReader(realisticStats));
            sink += parseWithLegacyDom(worstCaseStats);
            sink += WorldPlayTimeReader.readPlayTimeTicks(new StringReader(worstCaseStats));
        }
        assertTrue(sink > 0L);

        assertStreamingFasterThanDom("realistic-middle", realisticStats, measuredIterations, rounds, reporter);
        assertStreamingFasterThanDom("worst-case-last", worstCaseStats, measuredIterations, rounds, reporter);
    }

    private static void assertStreamingFasterThanDom(
            String label, String payload, int iterations, int rounds, TestReporter reporter) {
        long[] domTimes = new long[rounds];
        long[] streamTimes = new long[rounds];

        long domChecksum = 0L;
        long streamChecksum = 0L;
        for (int r = 0; r < rounds; r++) {
            if ((r & 1) == 0) {
                domChecksum += recordElapsedNanos(domTimes, r, () -> runLegacyDom(payload, iterations));
                streamChecksum += recordElapsedNanos(streamTimes, r, () -> runStreaming(payload, iterations));
            } else {
                streamChecksum += recordElapsedNanos(streamTimes, r, () -> runStreaming(payload, iterations));
                domChecksum += recordElapsedNanos(domTimes, r, () -> runLegacyDom(payload, iterations));
            }
        }
        assertEquals(domChecksum, streamChecksum);

        long domMedian = median(domTimes);
        long streamMedian = median(streamTimes);
        double reductionRatio = 1.0 - ((double) streamMedian / (double) domMedian);

        reporter.publishEntry(
                "worldPlayTimePerf-" + label,
                String.format(
                        "domMedianMs=%.2f streamMedianMs=%.2f speedup=%.2fx reduction=%.1f%% (%d chars x %d)",
                        domMedian / 1_000_000.0,
                        streamMedian / 1_000_000.0,
                        (double) domMedian / (double) streamMedian,
                        reductionRatio * 100.0,
                        payload.length(),
                        iterations));

        assertTrue(
                reductionRatio >= 0.10,
                String.format(
                        "Expected >=10%% speedup for %s, got %.1f%% (dom=%dns, stream=%dns)",
                        label,
                        reductionRatio * 100.0,
                        domMedian,
                        streamMedian));

        if (ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean threadMxBean
                && threadMxBean.isThreadAllocatedMemorySupported()
                && threadMxBean.isThreadAllocatedMemoryEnabled()) {
            long domAlloc = measureAllocatedBytes(threadMxBean, () -> runLegacyDom(payload, 50));
            long streamAlloc = measureAllocatedBytes(threadMxBean, () -> runStreaming(payload, 50));
            reporter.publishEntry(
                    "worldPlayTimeAlloc-" + label,
                    String.format("dom=%dB stream=%dB (50 calls)", domAlloc, streamAlloc));
            assertTrue(
                    streamAlloc < domAlloc / 2,
                    "Expected streaming allocation (" + streamAlloc + "B) to be well below DOM (" + domAlloc + "B)");
        }
    }

    private static long runLegacyDom(String payload, int iterations) {
        long sum = 0L;
        for (int i = 0; i < iterations; i++) {
            sum += parseWithLegacyDom(payload);
        }
        return sum;
    }

    private static long runStreaming(String payload, int iterations) {
        long sum = 0L;
        for (int i = 0; i < iterations; i++) {
            sum += WorldPlayTimeReader.readPlayTimeTicks(new StringReader(payload));
        }
        return sum;
    }

    private static long parseWithLegacyDom(String payload) {
        JsonElement parsed = JsonParser.parseReader(new StringReader(payload));
        if (parsed == null || !parsed.isJsonObject()) {
            return 0L;
        }
        JsonObject stats = parsed.getAsJsonObject().getAsJsonObject("stats");
        if (stats == null) {
            return 0L;
        }
        JsonObject custom = stats.getAsJsonObject("minecraft:custom");
        if (custom != null && custom.has("minecraft:play_time")) {
            return Math.max(0L, custom.get("minecraft:play_time").getAsLong());
        }
        return 0L;
    }

    private static long recordElapsedNanos(long[] target, int index, LongSupplier work) {
        long start = System.nanoTime();
        long result = work.getAsLong();
        target[index] = System.nanoTime() - start;
        return result;
    }

    private static void appendTrailingMinedCategory(StringBuilder sb, int entries) {
        sb.append("\"minecraft:mined\":{");
        for (int i = 0; i < entries; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append("\"minecraft:trailing_block_").append(i).append("\":").append(i * 3);
        }
        sb.append('}');
    }

    private static long median(long[] samples) {
        long[] copy = Arrays.copyOf(samples, samples.length);
        Arrays.sort(copy);
        return copy[copy.length / 2];
    }

    private static long measureAllocatedBytes(com.sun.management.ThreadMXBean bean, Runnable action) {
        long before = bean.getCurrentThreadAllocatedBytes();
        action.run();
        return bean.getCurrentThreadAllocatedBytes() - before;
    }

    private static String buildRealisticStatsJson(int otherCategories, int entriesPerCategory, boolean customInMiddle) {
        String[] categoryNames = {
            "minecraft:mined",
            "minecraft:crafted",
            "minecraft:used",
            "minecraft:picked_up",
            "minecraft:dropped",
            "minecraft:killed",
            "minecraft:killed_by"
        };
        int customIndex = customInMiddle ? otherCategories / 2 : otherCategories;
        StringBuilder sb = new StringBuilder(96_000);
        sb.append("{\n  \"stats\": {\n");
        int emitted = 0;
        int totalCategories = otherCategories + 1;
        for (int c = 0; c <= otherCategories; c++) {
            if (c == customIndex) {
                sb.append("    \"minecraft:custom\": {\n");
                for (int e = 0; e < 40; e++) {
                    String key = (e == 20) ? "minecraft:play_time" : ("minecraft:custom_stat_" + e);
                    long value = (e == 20) ? 1_234_567L : (e * 17L + 1L);
                    sb.append("      \"").append(key).append("\": ").append(value);
                    if (e < 39) {
                        sb.append(',');
                    }
                    sb.append('\n');
                }
                sb.append("    }");
                emitted++;
                if (emitted < totalCategories) {
                    sb.append(',');
                }
                sb.append('\n');
            }
            if (c < otherCategories) {
                sb.append("    \"").append(categoryNames[c % categoryNames.length]).append("\": {\n");
                for (int e = 0; e < entriesPerCategory; e++) {
                    sb.append("      \"minecraft:some_block_or_item_").append(e).append("\": ").append(e * 3 + 1);
                    if (e < entriesPerCategory - 1) {
                        sb.append(',');
                    }
                    sb.append('\n');
                }
                sb.append("    }");
                emitted++;
                if (emitted < totalCategories) {
                    sb.append(',');
                }
                sb.append('\n');
            }
        }
        sb.append("  },\n  \"DataVersion\": 4671\n}\n");
        return sb.toString();
    }

    private static final class CountingReader extends FilterReader {
        private long charsRead;

        private CountingReader(Reader in) {
            super(in);
        }

        @Override
        public int read() throws IOException {
            int ch = super.read();
            if (ch != -1) {
                charsRead++;
            }
            return ch;
        }

        @Override
        public int read(char[] cbuf, int off, int len) throws IOException {
            int count = super.read(cbuf, off, len);
            if (count > 0) {
                charsRead += count;
            }
            return count;
        }

        private long charsRead() {
            return charsRead;
        }
    }
}
