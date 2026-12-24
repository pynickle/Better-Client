package com.euphony.better_client.service;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Extracts singleplayer world play time from Minecraft player statistics JSON files using Gson's
 * streaming {@link JsonReader}, avoiding full JSON DOM allocation and exiting early once
 * {@code stats -> minecraft:custom -> minecraft:play_time} has been read.
 */
public final class WorldPlayTimeReader {
    private static final String STATS_KEY = "stats";
    private static final String CUSTOM_KEY = "minecraft:custom";
    private static final String PLAY_TIME_KEY = "minecraft:play_time";
    private static final DirectoryStream.Filter<Path> JSON_FILE_FILTER = path -> {
        Path fileName = path.getFileName();
        return fileName != null && fileName.toString().endsWith(".json");
    };

    private WorldPlayTimeReader() {
    }

    /**
     * Sums non-negative play time ticks across all {@code *.json} statistics files in
     * {@code statsDir}, isolating malformed or unreadable files and clamping the total to
     * {@link Integer#MAX_VALUE}.
     */
    public static int readTotalPlayTimeTicks(Path statsDir) {
        if (statsDir == null || !Files.isDirectory(statsDir)) {
            return 0;
        }

        long totalTicks = 0L;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(statsDir, JSON_FILE_FILTER)) {
            for (Path file : stream) {
                if (!Files.isRegularFile(file)) {
                    continue;
                }
                long ticks = readPlayTimeTicks(file);
                if (ticks > 0L) {
                    totalTicks = Math.min(Integer.MAX_VALUE, totalTicks + Math.min(Integer.MAX_VALUE, ticks));
                    if (totalTicks == Integer.MAX_VALUE) {
                        return Integer.MAX_VALUE;
                    }
                }
            }
        } catch (IOException | DirectoryIteratorException ignored) {
            // Ignore unreadable statistics directories.
        }
        return (int) totalTicks;
    }

    private static long readPlayTimeTicks(Path statsFile) {
        // JsonReader maintains its own char buffer and InputStreamReader buffers decoded bytes,
        // so wrapping in BufferedReader would add an unnecessary extra 16 KB char[] allocation.
        // Using UTF_8.newDecoder() preserves strict malformed-UTF-8 reporting like Files.newBufferedReader.
        try (Reader reader = new InputStreamReader(
                Files.newInputStream(statsFile), StandardCharsets.UTF_8.newDecoder())) {
            return readPlayTimeTicks(reader);
        } catch (Exception ignored) {
            // Ignore unreadable or malformed statistics files.
            return 0L;
        }
    }

    /**
     * Streams a statistics JSON payload and returns non-negative {@code minecraft:play_time} ticks,
     * stopping as soon as the value is read or the custom section ends.
     */
    public static long readPlayTimeTicks(Reader reader) {
        if (reader == null) {
            return 0L;
        }
        try {
            JsonReader jsonReader = new JsonReader(reader);
            if (!advanceToField(jsonReader, STATS_KEY)
                    || !advanceToField(jsonReader, CUSTOM_KEY)
                    || !advanceToField(jsonReader, PLAY_TIME_KEY)) {
                return 0L;
            }
            JsonToken token = jsonReader.peek();
            if (token == JsonToken.NUMBER) {
                return Math.max(0L, jsonReader.nextLong());
            }
            if (token == JsonToken.STRING) {
                return Math.max(0L, Long.parseLong(jsonReader.nextString()));
            }
            return 0L;
        } catch (Exception ignored) {
            // Ignore malformed or truncated statistics JSON.
            return 0L;
        }
    }

    private static boolean advanceToField(JsonReader jsonReader, String fieldName) throws IOException {
        if (jsonReader.peek() != JsonToken.BEGIN_OBJECT) {
            return false;
        }
        jsonReader.beginObject();
        while (jsonReader.hasNext()) {
            if (fieldName.equals(jsonReader.nextName())) {
                return true;
            }
            jsonReader.skipValue();
        }
        return false;
    }
}
