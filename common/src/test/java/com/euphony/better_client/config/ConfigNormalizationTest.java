package com.euphony.better_client.config;

import com.euphony.better_client.config.option.AutoAdaptMode;
import com.euphony.better_client.config.option.NewItemMarkerPosition;
import com.euphony.better_client.config.option.PotionBarPos;
import com.euphony.better_client.config.option.TotemBarRenderMode;
import com.euphony.better_client.config.option.TradingHudPos;
import com.euphony.better_client.service.BundlePanelSession;
import com.euphony.better_client.service.HistoryBoundary;
import com.euphony.better_client.service.MessageStacker;
import com.euphony.better_client.utils.enums.DurabilityTooltipStyle;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigNormalizationTest {
    @Test
    void legacyBooleansAndUnknownAutoAdaptModesNormalizeToAuto() {
        String json = """
                {
                  "enableBiomeTitle": true,
                  "enableDurabilityTooltip": false,
                  "enableNoExperimentalWarning": "unknown_mode",
                  "enableFoodBarWhileMounted": "enabled",
                  "enableExperienceBarWhileMounted": "DISABLED",
                  "enableHideAmbientEffects": null,
                  "enableMessageStacking": "enabled"
                }
                """;

        Config parsed = Config.fromJson(json);

        assertEquals(AutoAdaptMode.AUTO, parsed.enableBiomeTitle);
        assertEquals(AutoAdaptMode.AUTO, parsed.enableDurabilityTooltip);
        assertEquals(AutoAdaptMode.AUTO, parsed.enableNoExperimentalWarning);
        assertEquals(AutoAdaptMode.ENABLED, parsed.enableFoodBarWhileMounted);
        assertEquals(AutoAdaptMode.DISABLED, parsed.enableExperienceBarWhileMounted);
        assertEquals(AutoAdaptMode.AUTO, parsed.enableHideAmbientEffects);
        assertEquals(AutoAdaptMode.ENABLED, parsed.enableMessageStacking);
        assertTrue(parsed.hideAmbientEffectHud);
        assertTrue(parsed.hideAmbientEffectParticles);
    }

    @Test
    void nullFieldsAndOutOfRangeNumbersAreNormalizedSafely() {
        String json = """
                {
                  "bundlePanelView": null,
                  "durabilityTooltipStyle": null,
                  "tradingHudPos": null,
                  "totemBarRenderMode": null,
                  "potionBarPos": null,
                  "newItemMarkerPosition": null,
                  "posFormat": null,
                  "chatHistorySeparatorTemplate": null,
                  "enableMessageStacking": null,
                  "messageStackLookbackWindow": 0,
                  "messageStackMaxTimeWindowSeconds": -20,
                  "messageStackCounterTemplate": "   ",
                  "clickThroughContainers": null,
                  "chatMaxMessages": -50,
                  "fadingOutDuration": 0.0,
                  "speedMultiplier": -3.0,
                  "displayDuration": -1.0,
                  "fadeInTime": -5,
                  "fadeOutTime": -10,
                  "scale": 0.0,
                  "cooldownTime": -2.0,
                  "ctrlSpeedMultiplier": 0,
                  "trialSpawnerCooldown": 0,
                  "potionBarMaxEffects": -4
                }
                """;

        Config parsed = Config.fromJson(json);

        assertEquals(BundlePanelSession.View.MERGED, parsed.bundlePanelView);
        assertEquals(DurabilityTooltipStyle.NUMBER, parsed.durabilityTooltipStyle);
        assertEquals(TradingHudPos.TOP_RIGHT, parsed.tradingHudPos);
        assertEquals(TotemBarRenderMode.COMBINED, parsed.totemBarRenderMode);
        assertEquals(PotionBarPos.CENTER, parsed.potionBarPos);
        assertEquals(NewItemMarkerPosition.UPPER_LEFT, parsed.newItemMarkerPosition);
        assertEquals(Config.DEFAULTS.posFormat, parsed.posFormat);
        assertEquals(HistoryBoundary.DEFAULT_TEMPLATE, parsed.chatHistorySeparatorTemplate);
        assertEquals(AutoAdaptMode.AUTO, parsed.enableMessageStacking);
        assertEquals(1, parsed.messageStackLookbackWindow);
        assertEquals(0, parsed.messageStackMaxTimeWindowSeconds);
        assertEquals(MessageStacker.DEFAULT_COUNTER_TEMPLATE, parsed.messageStackCounterTemplate);
        assertFalse(parsed.clickThroughContainers.isEmpty());

        assertEquals(Config.MIN_CHAT_MAX_MESSAGES, parsed.chatMaxMessages);
        assertEquals(0.5, parsed.fadingOutDuration);
        assertEquals(0.1, parsed.speedMultiplier);
        assertEquals(0.0, parsed.displayDuration);
        assertEquals(0, parsed.fadeInTime);
        assertEquals(0, parsed.fadeOutTime);
        assertEquals(0.1, parsed.scale);
        assertEquals(0.0, parsed.cooldownTime);
        assertEquals(1, parsed.ctrlSpeedMultiplier);
        assertEquals(1L, parsed.trialSpawnerCooldown);
        assertEquals(0, parsed.potionBarMaxEffects);
    }

    @Test
    void readPngDimensionsReadsIhdrWithoutAwt() throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(24);
        buffer.put(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        buffer.putInt(13);
        buffer.put(new byte[]{'I', 'H', 'D', 'R'});
        buffer.putInt(1920);
        buffer.putInt(991);

        int[] dims = ConfigUtils.readPngDimensions(new ByteArrayInputStream(buffer.array()));
        assertArrayEquals(new int[]{1920, 991}, dims);

        assertNull(ConfigUtils.readPngDimensions(new ByteArrayInputStream(new byte[]{1, 2, 3, 4})));
    }
}
