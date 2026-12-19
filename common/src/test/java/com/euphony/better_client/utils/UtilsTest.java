package com.euphony.better_client.utils;

import com.euphony.better_client.utils.records.Timer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class UtilsTest {
    private static final Pattern INVALID_MC_FORMAT_SPECIFIER = Pattern.compile("%(?:\\d+\\$)?[dfxX]");

    @Test
    void pingColorsAlwaysCarryOpaqueAlpha() {
        int[] samples = {-1, 0, 50, 150, 299, 300, 599, 600, 999};
        for (int ping : samples) {
            int color = ColorUtils.getPingTextColor(ping);
            assertEquals(0xFF000000, color & 0xFF000000, "Alpha missing for ping " + ping);
        }
        assertEquals(ColorUtils.COLOR_UNKNOWN, ColorUtils.getPingTextColor(-1));
        assertEquals(ColorUtils.COLOR_GOOD, ColorUtils.getPingTextColor(42));
        assertEquals(ColorUtils.COLOR_NORMAL, ColorUtils.getPingTextColor(200));
        assertEquals(ColorUtils.COLOR_BAD, ColorUtils.getPingTextColor(400));
        assertEquals(ColorUtils.COLOR_VERY_BAD, ColorUtils.getPingTextColor(800));
    }

    @Test
    void formatUtilsReplacesPlaceholdersSafely() {
        assertNull(FormatUtils.format(null, Map.of("x", 1)));
        assertEquals("plain text", FormatUtils.format("plain text", Map.of("x", 1)));
        assertEquals("10, 64, -20", FormatUtils.format("{x}, { y }, {z}", Map.of("x", 10, "y", 64, "z", -20)));
        assertEquals("keep {missing}", FormatUtils.format("keep {missing}", Map.of("x", 1)));
        assertEquals("$1 \\path", FormatUtils.format("{val}", Map.of("val", "$1 \\path")));
    }

    @Test
    void stringUtilsToTitleCaseHandlesUnderscoresAndEdgeCases() {
        assertNull(StringUtils.toTitleCase(null));
        assertEquals("", StringUtils.toTitleCase(""));
        assertEquals("Top Right", StringUtils.toTitleCase("TOP_RIGHT"));
        assertEquals("Dark Forest", StringUtils.toTitleCase("_dark__forest_"));
    }

    @Test
    void timeUtilsAndTimerHandleNormalAndNonPositiveValues() {
        assertEquals("00:00", TimeUtils.formatTicks(-100));
        assertEquals("01:30", TimeUtils.formatTicks(1800));
        assertEquals("01:00:05", TimeUtils.formatTicksLong(72100));
        assertEquals("01:00:05", TimeUtils.formatTicksCompact(72100));
        assertEquals("05:00", TimeUtils.formatTicksCompact(6000));

        Timer zeroTimer = new Timer(100, 0);
        assertEquals(1.0, zeroTimer.getProgress(100));
        Timer normal = new Timer(100, 200);
        assertEquals(0.0, normal.getProgress(50));
        assertEquals(0.5, normal.getProgress(200));
        assertEquals(1.0, normal.getProgress(500));
    }

    @Test
    void localizationFilesHaveExactKeyParityAndValidMinecraftPlaceholders() throws IOException {
        JsonObject en = loadLang("/assets/better_client/lang/en_us.json");
        JsonObject zh = loadLang("/assets/better_client/lang/zh_cn.json");

        assertEquals(en.keySet(), zh.keySet(), "en_us.json and zh_cn.json keys must match");

        for (Map.Entry<String, JsonElement> entry : en.entrySet()) {
            String value = entry.getValue().getAsString();
            assertFalse(
                    INVALID_MC_FORMAT_SPECIFIER.matcher(value).find(),
                    "Unsupported Minecraft format specifier in en_us.json key " + entry.getKey() + ": " + value);
        }
        for (Map.Entry<String, JsonElement> entry : zh.entrySet()) {
            String value = entry.getValue().getAsString();
            assertFalse(
                    INVALID_MC_FORMAT_SPECIFIER.matcher(value).find(),
                    "Unsupported Minecraft format specifier in zh_cn.json key " + entry.getKey() + ": " + value);
        }
    }

    private static JsonObject loadLang(String resourcePath) throws IOException {
        try (InputStream stream = UtilsTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(stream, "Missing resource: " + resourcePath);
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }
}
