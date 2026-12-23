package com.euphony.better_client.config;

import com.euphony.better_client.BetterClient;
import com.euphony.better_client.config.option.AutoAdaptMode;
import com.euphony.better_client.config.option.NewItemMarkerPosition;
import com.euphony.better_client.config.option.PotionBarPos;
import com.euphony.better_client.config.option.TotemBarRenderMode;
import com.euphony.better_client.config.option.TradingHudPos;
import com.euphony.better_client.platform.Platform;
import com.euphony.better_client.service.HistoryBoundary;
import com.euphony.better_client.service.BundlePanelSession;
import com.euphony.better_client.service.MessageStacker;
import com.euphony.better_client.utils.enums.DurabilityTooltipStyle;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import static com.euphony.better_client.BetterClient.LOGGER;
import static com.euphony.better_client.BetterClient.config;

public class Config {
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    AutoAdaptMode.class,
                    (JsonDeserializer<AutoAdaptMode>) (json, type, context) -> {
                        // Legacy booleans predate the automatic mode and migrate to its new default.
                        if (json.isJsonNull()
                                || (json.isJsonPrimitive() && json.getAsJsonPrimitive().isBoolean())) {
                            return AutoAdaptMode.AUTO;
                        }
                        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
                            try {
                                return AutoAdaptMode.valueOf(json.getAsString().trim().toUpperCase(Locale.ROOT));
                            } catch (IllegalArgumentException ignored) {
                                return AutoAdaptMode.AUTO;
                            }
                        }
                        return AutoAdaptMode.AUTO;
                    })
            .setPrettyPrinting()
            .create();

    public static final Config DEFAULTS = new Config();

    public boolean enableFadingNightVision = true;
    public double fadingOutDuration = 3.0D;

    public boolean enableBetterPingDisplay = true;
    public boolean enableDefaultPingBars = false;

    public static final int MIN_CHAT_MAX_MESSAGES = 1;
    public static final int MAX_CHAT_MAX_MESSAGES = 32768;

    public boolean enableLongerChatHistory = true;
    public int chatMaxMessages = 4096;
    public boolean enableTimeStamp = true;
    public int timeStampColor = 0xEE46FF;
    public boolean enableChatMentionAutocomplete = true;
    public int chatMentionColor = 0x55FFFF;

    public boolean enableFasterClimbing = false;
    public boolean enableFasterUpward = true;
    public boolean enableFasterDownward = true;
    public boolean enableScaffolding = true;
    public double speedMultiplier = 2.0D;

    public AutoAdaptMode enableBiomeTitle = AutoAdaptMode.AUTO;
    public boolean hideInF3 = true;
    public boolean hideInF1 = true;
    public double displayDuration = 1.5;
    public int fadeInTime = 20;
    public int fadeOutTime = 20;
    public double scale = 2.1D;
    public int biomeTitleYOffset = -10;
    public int biomeTitleColor = 0xFFFFFF;
    public double cooldownTime = 1.5D;
    public boolean enableModName = false;
    public boolean enableUndergroundUpdate = false;
    public boolean enableFirstEntryOnly = false;

    public boolean enableBookScroll = true;
    public int ctrlSpeedMultiplier = 5;
    public boolean enablePageTurnSound = true;

    public boolean enableMusicPause = true;
    public boolean pauseUiSound = false;

    public boolean enableFastTrading = true;
    public boolean enableAltKey = true;

    public AutoAdaptMode enableNoExperimentalWarning = AutoAdaptMode.AUTO;
    public boolean enableExperimentalDisplay = true;

    public boolean enableBundleUp = true;
    public boolean enableBundlePanel = true;
    public boolean bundlePanelExpanded = true;
    public BundlePanelSession.View bundlePanelView = BundlePanelSession.View.MERGED;

    public boolean enableClickThrough = true;
    public boolean clickThroughOnlyContainers = true;
    public boolean clickThroughSneakToDye = false;
    public List<String> clickThroughContainers = new ArrayList<>(List.of(
            "minecraft:ender_chest",
            "minecraft:vault",
            "minecraft:composter",
            "minecraft:respawn_anchor",
            "minecraft:jukebox",
            "minecraft:decorated_pot",
            "minecraft:chiseled_bookshelf",
            "minecraft:beacon",
            "minecraft:stonecutter",
            "minecraft:grindstone",
            "minecraft:crafting_table"));

    public AutoAdaptMode enableDurabilityTooltip = AutoAdaptMode.AUTO;
    public DurabilityTooltipStyle durabilityTooltipStyle = DurabilityTooltipStyle.NUMBER;
    public boolean showDurabilityWhenNotDamaged = true;
    public boolean showDurabilityHint = true;

    public boolean enableTradingHud = true;
    public boolean enableTradingHudWhileSneaking = true;
    public int tradingHudXOffset = 0;
    public int tradingHudYOffset = 0;
    public TradingHudPos tradingHudPos = TradingHudPos.TOP_RIGHT;
    public boolean renderRealCostDirectly = true;

    public boolean enableAxolotlBucketFix = true;

    public boolean enableChatHistoryRetention = true;
    public boolean enablePersistentChatStorage = true;
    public String chatHistorySeparatorTemplate = HistoryBoundary.DEFAULT_TEMPLATE;

    public AutoAdaptMode enableMessageStacking = AutoAdaptMode.AUTO;
    public int messageStackLookbackWindow = MessageStacker.DEFAULT_LOOKBACK_WINDOW;
    public int messageStackMaxTimeWindowSeconds = MessageStacker.DEFAULT_TIME_WINDOW_SECONDS;
    public String messageStackCounterTemplate = MessageStacker.DEFAULT_COUNTER_TEMPLATE;

    public boolean enableBookSaveConfirmation = true;

    public boolean enableDisplayRemainingSales = true;

    public boolean enableGlowingEnderEye = true;
    public boolean enableDroppedGlowingEnderEye = true;

    public boolean enableWorldIconUpdate = false;

    public boolean enableFullBrightnessToggle = true;

    public boolean enableCompassTooltip = true;
    public boolean enableNormalCompassTooltip = true;
    public boolean enableLodestoneTooltip = true;
    public boolean enableRecoveryCompassTooltip = true;

    public boolean enableSuspiciousStewTooltip = true;

    public boolean enableChatFormatter = true;
    public String posFormat = "{x}, {y}, {z}";

    public boolean enableWorldPlayTime = true;
    public int worldPlayTimeColor = 0xFF808080;

    public boolean enableTrialSpawnerTimer = true;
    public boolean timerSeenThroughWalls = false;
    public boolean highSensitivityMode = true;
    public long trialSpawnerCooldown = 1800;
    public boolean enableDynamicTimerColor = true;
    public int timerColor = 0xFFFF88FF;
    public boolean enableDropShadow = true;

    public boolean enableInvisibleItemFrame = true;

    public boolean enableLowerShield = true;
    public double shieldOffset = -2;

    public boolean enableTotemBar = true;
    public TotemBarRenderMode totemBarRenderMode = TotemBarRenderMode.COMBINED;
    public int totemBarYOffset = 0;

    public boolean enablePotionBar = false;
    public boolean showVanillaEffectHud = false;
    public int potionBarMaxEffects = 3;
    public PotionBarPos potionBarPos = PotionBarPos.CENTER;
    public int potionBarXOffset = 0;
    public int potionBarYOffset = 0;
    public boolean autoAdaptPotionBarYOffset = true;

    public AutoAdaptMode enableFoodBarWhileMounted = AutoAdaptMode.AUTO;
    public AutoAdaptMode enableExperienceBarWhileMounted = AutoAdaptMode.AUTO;

    public AutoAdaptMode enableHideAmbientEffects = AutoAdaptMode.AUTO;
    public boolean hideAmbientEffectHud = true;
    public boolean hideAmbientEffectParticles = true;

    public boolean enableClientWeather = true;

    public boolean enableNewItemMarker = false;
    public boolean clearNewItemMarkerOnHover = true;
    public boolean clearNewItemMarkerOnSelect = true;
    public boolean clearNewItemMarkerOnInventoryClose = false;
    public boolean showNewItemMarkerOnHotbar = true;
    public NewItemMarkerPosition newItemMarkerPosition = NewItemMarkerPosition.UPPER_LEFT;

    public Config() {
    }

    public static Config create() {
        config = new Config();
        load();
        return config;
    }

    public static void load() {
        Path basePath = PlatformPaths.BASE_PATH;
        Path configPath = PlatformPaths.PATH;
        if (Files.notExists(basePath)) {
            try {
                Files.createDirectories(basePath);
            } catch (Exception e) {
                LOGGER.error("Couldn't create config directory: ", e);
                return;
            }
        }
        if (Files.notExists(configPath)) {
            save();
            return;
        }
        try {
            Config loaded = fromJson(Files.readString(configPath));
            String migratedTemplate = HistoryBoundary.migrateTemplate(loaded.chatHistorySeparatorTemplate);
            if (!Objects.equals(migratedTemplate, loaded.chatHistorySeparatorTemplate)) {
                loaded.chatHistorySeparatorTemplate = migratedTemplate;
                config = loaded;
                save();
                return;
            }
            config = loaded;
        } catch (Exception e) {
            LOGGER.error("Couldn't load config file: ", e);
        }
    }

    /** Parses a JSON document into a validated and normalized {@link Config}. */
    public static Config fromJson(String json) {
        Config loaded = GSON.fromJson(json, Config.class);
        if (loaded == null) {
            throw new IllegalStateException("Config document is null");
        }
        loaded.normalize();
        return loaded;
    }

    public static int clampChatMaxMessages(int chatMaxMessages) {
        return Math.clamp(chatMaxMessages, MIN_CHAT_MAX_MESSAGES, MAX_CHAT_MAX_MESSAGES);
    }

    /** Restores safe defaults for missing/null fields and clamps numeric values to valid bounds. */
    public void normalize() {
        if (bundlePanelView == null) bundlePanelView = BundlePanelSession.View.MERGED;
        if (enableDurabilityTooltip == null) enableDurabilityTooltip = AutoAdaptMode.AUTO;
        if (enableNoExperimentalWarning == null) enableNoExperimentalWarning = AutoAdaptMode.AUTO;
        if (enableFoodBarWhileMounted == null) enableFoodBarWhileMounted = AutoAdaptMode.AUTO;
        if (enableExperienceBarWhileMounted == null) enableExperienceBarWhileMounted = AutoAdaptMode.AUTO;
        if (enableHideAmbientEffects == null) enableHideAmbientEffects = AutoAdaptMode.AUTO;
        if (enableBiomeTitle == null) enableBiomeTitle = AutoAdaptMode.AUTO;
        if (enableMessageStacking == null) enableMessageStacking = AutoAdaptMode.AUTO;
        if (durabilityTooltipStyle == null) durabilityTooltipStyle = DurabilityTooltipStyle.NUMBER;
        if (tradingHudPos == null) tradingHudPos = TradingHudPos.TOP_RIGHT;
        if (totemBarRenderMode == null) totemBarRenderMode = TotemBarRenderMode.COMBINED;
        if (potionBarPos == null) potionBarPos = PotionBarPos.CENTER;
        if (newItemMarkerPosition == null) newItemMarkerPosition = NewItemMarkerPosition.UPPER_LEFT;
        if (posFormat == null) posFormat = DEFAULTS.posFormat;
        if (chatHistorySeparatorTemplate == null) chatHistorySeparatorTemplate = HistoryBoundary.DEFAULT_TEMPLATE;
        if (messageStackCounterTemplate == null || messageStackCounterTemplate.isBlank()) {
            messageStackCounterTemplate = MessageStacker.DEFAULT_COUNTER_TEMPLATE;
        }

        if (clickThroughContainers == null) {
            clickThroughContainers = new ArrayList<>(DEFAULTS.clickThroughContainers);
        } else {
            List<String> sanitized = new ArrayList<>(clickThroughContainers.size());
            for (String entry : clickThroughContainers) {
                if (entry != null && !entry.isBlank()) {
                    sanitized.add(entry.trim());
                }
            }
            clickThroughContainers = sanitized;
        }

        chatMaxMessages = clampChatMaxMessages(chatMaxMessages);
        messageStackLookbackWindow = Math.clamp(messageStackLookbackWindow, 1, MessageStacker.MAX_LOOKBACK_WINDOW);
        messageStackMaxTimeWindowSeconds =
                Math.clamp(messageStackMaxTimeWindowSeconds, 0, MessageStacker.MAX_TIME_WINDOW_SECONDS);
        fadingOutDuration = clampFinite(fadingOutDuration, 0.5, 60.0, DEFAULTS.fadingOutDuration);
        speedMultiplier = clampFinite(speedMultiplier, 0.1, 20.0, DEFAULTS.speedMultiplier);
        displayDuration = clampFinite(displayDuration, 0.0, 60.0, DEFAULTS.displayDuration);
        fadeInTime = Math.max(0, fadeInTime);
        fadeOutTime = Math.max(0, fadeOutTime);
        scale = clampFinite(scale, 0.1, 10.0, DEFAULTS.scale);
        cooldownTime = clampFinite(cooldownTime, 0.0, 60.0, DEFAULTS.cooldownTime);
        ctrlSpeedMultiplier = Math.max(1, ctrlSpeedMultiplier);
        trialSpawnerCooldown = Math.max(1L, trialSpawnerCooldown);
        potionBarMaxEffects = Math.max(0, potionBarMaxEffects);
    }

    private static double clampFinite(double value, double min, double max, double fallback) {
        if (!Double.isFinite(value)) {
            return fallback;
        }
        return Math.clamp(value, min, max);
    }

    public boolean isDurabilityTooltipEnabled() {
        return enableDurabilityTooltip.resolve(!LoadedMods.DURABILITY_TOOLTIP_MOD_LOADED);
    }

    public boolean isNoExperimentalWarningEnabled() {
        return enableNoExperimentalWarning.resolve(!LoadedMods.EXPERIMENTAL_WARNING_MOD_LOADED);
    }

    public int getPotionBarYOffset() {
        return autoAdaptPotionBarYOffset && LoadedMods.JADE_LOADED ? 23 : potionBarYOffset;
    }

    public boolean isFoodBarWhileMountedEnabled() {
        return enableFoodBarWhileMounted.resolve(!isMountedFoodBarModLoaded());
    }

    public boolean isMountedFoodBarModLoaded() {
        return LoadedMods.BETTER_MOUNT_HUD_LOADED || LoadedMods.LEAVE_MY_BARS_ALONE_LOADED;
    }

    public boolean isExperienceBarWhileMountedEnabled() {
        return enableExperienceBarWhileMounted.resolve(!LoadedMods.LEAVE_MY_BARS_ALONE_LOADED);
    }

    public boolean isBiomeTitleEnabled() {
        return enableBiomeTitle.resolve(!LoadedMods.TRAVELERS_TITLES_LOADED);
    }

    public boolean isHideAmbientEffectsEnabled() {
        return enableHideAmbientEffects.resolve(!LoadedMods.HIDDEN_BEACON_HUD_AND_PARTICLES_LOADED);
    }

    public boolean isMessageStackingEnabled() {
        return enableMessageStacking.resolve(!LoadedMods.MESSAGE_STACKING_MOD_LOADED);
    }

    public static void save() {
        try {
            if (Files.notExists(PlatformPaths.BASE_PATH)) {
                Files.createDirectories(PlatformPaths.BASE_PATH);
            }
            Files.writeString(PlatformPaths.TEMP_PATH, GSON.toJson(config) + System.lineSeparator());
            replaceConfigFile();
        } catch (Exception e) {
            LOGGER.error("Couldn't save config file: ", e);
        }
    }

    private static void replaceConfigFile() throws IOException {
        try {
            Files.move(
                    PlatformPaths.TEMP_PATH,
                    PlatformPaths.PATH,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            // A same-directory move still replaces the previous file only when the new file is complete.
            Files.move(PlatformPaths.TEMP_PATH, PlatformPaths.PATH, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static boolean containsAny(Set<String> loadedModIds, String... modIds) {
        for (String modId : modIds) {
            if (loadedModIds.contains(modId)) {
                return true;
            }
        }
        return false;
    }

    private static final class PlatformPaths {
        private static final Path BASE_PATH = Platform.getConfigFolder().resolve(BetterClient.MOD_ID);
        private static final Path PATH = BASE_PATH.resolve("client.json");
        private static final Path TEMP_PATH = BASE_PATH.resolve("client.json.tmp");
    }

    private static final class LoadedMods {
        private static final Set<String> LOADED_MOD_IDS = Set.copyOf(Platform.getModIds());
        private static final boolean DURABILITY_TOOLTIP_MOD_LOADED = containsAny(
                LOADED_MOD_IDS, "durabilitytooltip", "rmes-durability-tooltips", "durabilityviewer");
        private static final boolean EXPERIMENTAL_WARNING_MOD_LOADED = containsAny(
                LOADED_MOD_IDS, "hideexperimentalwarning", "yeetusexperimentus", "experimentalist");
        private static final boolean JADE_LOADED = LOADED_MOD_IDS.contains("jade");
        private static final boolean BETTER_MOUNT_HUD_LOADED = LOADED_MOD_IDS.contains("bettermounthud");
        private static final boolean LEAVE_MY_BARS_ALONE_LOADED = LOADED_MOD_IDS.contains("leavemybarsalone");
        private static final boolean TRAVELERS_TITLES_LOADED = LOADED_MOD_IDS.contains("travelerstitles");
        private static final boolean HIDDEN_BEACON_HUD_AND_PARTICLES_LOADED = LOADED_MOD_IDS.contains("hbhap");
        private static final boolean MESSAGE_STACKING_MOD_LOADED =
                containsAny(LOADED_MOD_IDS, "compactchat", "compact-chat", "chatpatches");
    }

}
