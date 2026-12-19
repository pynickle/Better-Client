package com.euphony.better_client.client.events;

import com.euphony.better_client.service.BiomeTitleGate;
import com.euphony.better_client.utils.JsonUtils;
import com.euphony.better_client.utils.mc.BiomeUtils;
import com.euphony.better_client.utils.mc.DataUtils;
import com.euphony.better_client.utils.mc.LevelUtils;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3x2fStack;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static com.euphony.better_client.BetterClient.LOGGER;
import static com.euphony.better_client.BetterClient.config;

public class BiomeTitleEvent {
    private static final int MAX_ALPHA = 255;
    private static final int TICKS_PER_SECOND = 20;

    private static Biome previousBiome;
    private static ResourceKey<Biome> displayBiome;
    private static int displayTime = 0;
    private static int alpha = 0;
    private static int cooldownTime = 0;
    private static int fadeTimer = 0;
    private static boolean complete = false;
    private static boolean fadingIn = false;

    private static final TagKey<Biome> CAVE_BIOMES = TagKey.create(Registries.BIOME, Identifier.withDefaultNamespace("is_cave"));
    private static final TagKey<Biome> COMMON_CAVE_BIOMES = TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("c", "is_cave"));
    private static final Set<ResourceKey<Biome>> VISITED_BIOMES = Collections.synchronizedSet(new HashSet<>());
    private static final Object BIOME_VISIT_LOCK = new Object();

    private static final Path BASE_PATH = DataUtils.getDataDir();
    private static final Path BIOME_VISITS_PATH = BASE_PATH.resolve("biome_visits.json");
    private static final Path BIOME_VISITS_TEMP_PATH = BASE_PATH.resolve("biome_visits.json.tmp");
    private static JsonObject persistedBiomeVisits = new JsonObject();
    private static boolean persistedBiomeVisitsLoaded;
    private static boolean biomeVisitSaveScheduled;
    private static boolean biomeVisitSaveDirty;
    private static String currentWorldId = "";
    private static ResourceKey<Biome> cachedBiomeKey;
    private static boolean cachedModNameEnabled;
    private static Component cachedBiomeName;
    private record SkyCover(Level level, BlockPos pos, long tick, boolean covered) {}
    private static SkyCover skyCover;

    private BiomeTitleEvent() {
    }

    /**
     * Saves visited biome data to a JSON file asynchronously.
     * Moved to a background thread to prevent game freeze/stutter during rendering.
     */
    private static void saveBiomeVisits() {
        if (!config.enableFirstEntryOnly) return;

        ensureBiomeVisitsLoaded();
        synchronized (BIOME_VISIT_LOCK) {
            updateCurrentWorldBiomeSnapshot(currentWorldId);
            biomeVisitSaveDirty = true;
            if (biomeVisitSaveScheduled) {
                return;
            }
            biomeVisitSaveScheduled = true;
        }

        Util.ioPool().execute(() -> {
            while (true) {
                JsonObject snapshot;
                synchronized (BIOME_VISIT_LOCK) {
                    if (!biomeVisitSaveDirty) {
                        biomeVisitSaveScheduled = false;
                        return;
                    }

                    biomeVisitSaveDirty = false;
                    snapshot = persistedBiomeVisits.deepCopy();
                }

                try {
                    if (Files.notExists(BASE_PATH)) {
                        Files.createDirectories(BASE_PATH);
                    }
                    Files.writeString(BIOME_VISITS_TEMP_PATH, JsonUtils.GSON.toJson(snapshot), StandardCharsets.UTF_8);
                    try {
                        Files.move(
                                BIOME_VISITS_TEMP_PATH,
                                BIOME_VISITS_PATH,
                                StandardCopyOption.ATOMIC_MOVE,
                                StandardCopyOption.REPLACE_EXISTING);
                    } catch (AtomicMoveNotSupportedException e) {
                        Files.move(BIOME_VISITS_TEMP_PATH, BIOME_VISITS_PATH, StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (IOException e) {
                    LOGGER.error("Couldn't save biome visits: ", e);
                    synchronized (BIOME_VISIT_LOCK) {
                        // A visit that arrived during this write still needs the worker.
                        // Leaving the latch set would skip every later save this session.
                        if (biomeVisitSaveDirty) {
                            continue;
                        }
                        biomeVisitSaveScheduled = false;
                    }
                    return;
                }
            }
        });
    }

    /**
     * Loads visited biome data from disk.
     */
    private static void loadBiomeVisits(ClientLevel level) {
        if (!config.enableFirstEntryOnly) return;

        ensureBiomeVisitsLoaded();
        synchronized (VISITED_BIOMES) {
            VISITED_BIOMES.clear();
        }

        String worldId = LevelUtils.getCurrentWorldKey(level);
        String legacyWorldId = LevelUtils.getCurrentSessionKey(level) + "_minecraft:dimension";
        synchronized (BIOME_VISIT_LOCK) {
            currentWorldId = worldId;
            loadVisitedBiomesFromKey(worldId);
            if (!legacyWorldId.equals(worldId)) {
                loadVisitedBiomesFromKey(legacyWorldId);
            }
        }
    }

    private static void loadVisitedBiomesFromKey(String key) {
        if (persistedBiomeVisits.has(key) && persistedBiomeVisits.get(key).isJsonArray()) {
            JsonArray biomes = persistedBiomeVisits.getAsJsonArray(key);
            for (JsonElement elem : biomes) {
                if (!elem.isJsonPrimitive() || !elem.getAsJsonPrimitive().isString()) {
                    continue;
                }
                Identifier biomeLoc = Identifier.tryParse(elem.getAsString());
                if (biomeLoc != null) {
                    ResourceKey<Biome> biomeKey = ResourceKey.create(Registries.BIOME, biomeLoc);
                    VISITED_BIOMES.add(biomeKey);
                }
            }
        }
    }

    /**
     * Tick update logic.
     */
    public static void clientPre(Minecraft minecraft) {
        if (!complete || minecraft.isPaused()) return;

        if (fadingIn) {
            handleFadeIn();
        } else {
            handleDisplay();
        }
    }

    /**
     * Main rendering method.
     */
    public static void renderBiomeInfo(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
        if (!shouldRender()) return;

        Minecraft mc = Minecraft.getInstance();
        Entity player = mc.getCameraEntity();
        if (player == null) return;

        BlockPos pos = player.blockPosition();
        if (mc.level == null || !mc.level.isLoaded(pos)) return;

        Holder<Biome> biomeHolder = mc.level.getBiome(pos);
        if (!biomeHolder.isBound()) return;

        Biome currentBiome = biomeHolder.value();

        if (shouldUpdateBiome(biomeHolder, currentBiome, pos, mc)) {
            updateBiomeDisplay(biomeHolder);
        }

        if (alpha > 0 && displayBiome != null) {
            renderBiomeTitle(guiGraphics, mc);
        }
    }

    /**
     * Reset state on level load.
     */
    public static void clientLevelLoad(ClientLevel level) {
        resetDisplayState();
        complete = true;
        loadBiomeVisits(level);
    }

    /**
     * Clears transient display and world references when disconnecting or unloading a level.
     */
    public static void reset() {
        resetDisplayState();
        complete = false;
        synchronized (VISITED_BIOMES) {
            VISITED_BIOMES.clear();
        }
        synchronized (BIOME_VISIT_LOCK) {
            currentWorldId = "";
        }
    }

    private static void resetDisplayState() {
        previousBiome = null;
        displayBiome = null;
        cachedBiomeKey = null;
        cachedBiomeName = null;
        displayTime = 0;
        alpha = 0;
        cooldownTime = 0;
        fadeTimer = 0;
        fadingIn = false;
        skyCover = null;
    }


    private static void handleFadeIn() {
        if (fadeTimer < config.fadeInTime) {
            fadeTimer++;
            alpha = calculateAlpha(fadeTimer, config.fadeInTime);
        } else {
            completeFadeIn();
        }
    }

    private static void handleDisplay() {
        if (displayTime > 0) {
            displayTime--;
        } else if (fadeTimer > 0) {
            fadeTimer--;
            alpha = calculateAlpha(fadeTimer, config.fadeOutTime);
        } else if (cooldownTime > 0) {
            cooldownTime--;
        }
    }

    private static void completeFadeIn() {
        fadeTimer = config.fadeOutTime;
        fadingIn = false;
        displayTime = (int) (config.displayDuration * TICKS_PER_SECOND);
        alpha = MAX_ALPHA;
    }

    private static int calculateAlpha(int timer, int maxTime) {
        if (maxTime <= 0) return MAX_ALPHA;
        return Math.clamp((int) ((float) MAX_ALPHA / maxTime * timer), 0, MAX_ALPHA);
    }

    private static boolean shouldRender() {
        return complete && config.isBiomeTitleEnabled();
    }

    private static boolean isCaveBiome(Level level, Holder<Biome> biome) {
        var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        if (biomes.get(CAVE_BIOMES).isPresent()) return biome.is(CAVE_BIOMES);
        if (biomes.get(COMMON_CAVE_BIOMES).isPresent()) return biome.is(COMMON_CAVE_BIOMES);
        // Vanilla worlds before 26.4 supply neither tag.
        return biome.is(Biomes.DRIPSTONE_CAVES) || biome.is(Biomes.LUSH_CAVES) || biome.is(Biomes.DEEP_DARK);
    }

    private static boolean shouldUpdateBiome(Holder<Biome> biomeHolder, Biome currentBiome, BlockPos pos, Minecraft mc) {
        if (previousBiome == currentBiome || cooldownTime > 0 || mc.level == null) return false;

        boolean covered = isCoveredFromSky(mc.level, pos);
        boolean caveBiome = isCaveBiome(mc.level, biomeHolder);
        if (BiomeTitleGate.blockedByCover(config.enableUndergroundUpdate, covered, caveBiome)) {
            return false;
        }

        if (config.enableFirstEntryOnly) {
            return biomeHolder
                    .unwrapKey()
                    .map(key -> {
                        synchronized (VISITED_BIOMES) {
                            if (VISITED_BIOMES.contains(key)) {
                                return false;
                            }
                            VISITED_BIOMES.add(key);
                        }
                        saveBiomeVisits();
                        return true;
                    })
                    .orElse(false);
        }

        return true;
    }

    private static void updateBiomeDisplay(Holder<Biome> biomeHolder) {
        previousBiome = biomeHolder.value();
        biomeHolder.unwrapKey().ifPresent(BiomeTitleEvent::initializeBiomeDisplay);
    }

    private static void initializeBiomeDisplay(ResourceKey<Biome> key) {
        cooldownTime = (int) (config.cooldownTime * TICKS_PER_SECOND);
        displayBiome = key;
        displayTime = 0;
        alpha = 0;
        fadeTimer = 0;
        fadingIn = true;
    }

    private static void renderBiomeTitle(GuiGraphicsExtractor guiGraphics, Minecraft mc) {
        if (shouldHideDisplay(mc)) return;

        Font font = mc.font;
        float scale = (float) config.scale;

        Matrix3x2fStack pose = guiGraphics.pose();
        pose.pushMatrix();

        pose.translate((float) (guiGraphics.guiWidth() / 2D), (float) (guiGraphics.guiHeight() / 2D));
        pose.scale(scale, scale);

        Component biomeName = getBiomeName(displayBiome);
        int textWidth = font.width(biomeName);
        int y = -font.wordWrapHeight(biomeName, 999) / 2 + config.biomeTitleYOffset;
        int color = (config.biomeTitleColor & 0x00FFFFFF) | (alpha << 24);

        guiGraphics.text(font, biomeName, (-textWidth / 2), y, color, true);

        pose.popMatrix();
    }

    /**
     * Solid terrain above the player's body blocks a surface title.
     * The supporting block under the feet is opaque, so its sky light is 0 and cannot be used here.
     * Leaves and fluids are skipped; one leaf or the water surface is not underground.
     */
    private static boolean isCoveredFromSky(Level level, BlockPos origin) {
        // Recheck each tick in case blocks change above a stationary player.
        long tick = level.getGameTime();
        if (skyCover == null || skyCover.level() != level || skyCover.tick() != tick || !skyCover.pos().equals(origin)) {
            skyCover = new SkyCover(level, origin.immutable(), tick, computeCoveredFromSky(level, origin));
        }
        return skyCover.covered();
    }

    private static boolean computeCoveredFromSky(Level level, BlockPos origin) {
        if (!level.dimensionType().hasSkyLight() || level.canSeeSky(origin)) {
            return false;
        }

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(origin.getX(), origin.getY(), origin.getZ());
        // getMaxY() is the highest legal block Y.
        int maxY = level.getMaxY();
        for (int y = origin.getY(); y <= maxY; y++) {
            cursor.setY(y);
            BlockState state = level.getBlockState(cursor);
            if (state.isAir() || !state.getFluidState().isEmpty() || state.is(BlockTags.LEAVES)) {
                continue;
            }
            if (!state.propagatesSkylightDown()) {
                return true;
            }
        }
        return false;
    }

    private static boolean shouldHideDisplay(Minecraft mc) {
        return (mc.gui.hud.isHidden() && config.hideInF1) || (mc.getDebugOverlay().showDebugScreen() && config.hideInF3);
    }

    private static Component getBiomeName(ResourceKey<Biome> key) {
        if (key != cachedBiomeKey || cachedModNameEnabled != config.enableModName || cachedBiomeName == null) {
            cachedBiomeKey = key;
            cachedModNameEnabled = config.enableModName;
            cachedBiomeName = BiomeUtils.createBiomeDisplayComponent(key, config.enableModName);
        }
        return cachedBiomeName;
    }

    private static void ensureBiomeVisitsLoaded() {
        synchronized (BIOME_VISIT_LOCK) {
            if (persistedBiomeVisitsLoaded) {
                return;
            }

            if (Files.notExists(BIOME_VISITS_PATH)) {
                persistedBiomeVisits = new JsonObject();
                persistedBiomeVisitsLoaded = true;
                return;
            }

            try (Reader reader = Files.newBufferedReader(BIOME_VISITS_PATH, StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                persistedBiomeVisits = parsed != null && parsed.isJsonObject()
                        ? parsed.getAsJsonObject()
                        : new JsonObject();
            } catch (IOException | JsonParseException | IllegalStateException e) {
                persistedBiomeVisits = new JsonObject();
                LOGGER.error("Couldn't load biome visits: ", e);
            }

            persistedBiomeVisitsLoaded = true;
        }
    }

    private static void updateCurrentWorldBiomeSnapshot(String worldId) {
        JsonArray biomeArray = new JsonArray();
        synchronized (VISITED_BIOMES) {
            for (ResourceKey<Biome> biome : VISITED_BIOMES) {
                biomeArray.add(biome.identifier().toString());
            }
        }
        persistedBiomeVisits.add(worldId, biomeArray);
    }
}
