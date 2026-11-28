package com.euphony.better_client.service;

import com.euphony.better_client.utils.mc.DataUtils;
import com.euphony.better_client.utils.mc.LevelUtils;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.euphony.better_client.BetterClient.LOGGER;

public class ItemFrameVisibilityManager {
    private static final Map<String, Set<BlockPos>> hiddenFramesByWorld = new HashMap<>();
    private static final Set<BlockPos> currentWorldHiddenFrames = new HashSet<>();
    private static final String LEGACY_FILE_NAME = "item_frame_visibility.json";

    private static String currentWorldId = "";
    private static boolean legacyFileRemoved;

    private ItemFrameVisibilityManager() {
    }

    public static void clientLevelLoad(ClientLevel level) {
        removeLegacyFile();
        activateWorld(LevelUtils.getCurrentWorldKey(level));
    }

    /**
     * Toggles whether the item frame at this position is hidden for the current world.
     * The choice lasts until the client exits.
     */
    public static void toggleFrameVisibility(BlockPos pos) {
        if (!currentWorldHiddenFrames.add(pos)) {
            currentWorldHiddenFrames.remove(pos);
        }
        rememberCurrentWorld();
    }

    /**
     * Checks if the item frame at the given position should be hidden.
     */
    public static boolean isFrameHidden(BlockPos pos) {
        return currentWorldHiddenFrames.contains(pos);
    }

    private static void activateWorld(String worldId) {
        if (worldId.equals(currentWorldId)) {
            return;
        }

        rememberCurrentWorld();
        currentWorldId = worldId;
        currentWorldHiddenFrames.clear();
        Set<BlockPos> stored = hiddenFramesByWorld.get(worldId);
        if (stored != null) {
            currentWorldHiddenFrames.addAll(stored);
        }
    }

    private static void rememberCurrentWorld() {
        if (currentWorldHiddenFrames.isEmpty()) {
            hiddenFramesByWorld.remove(currentWorldId);
            return;
        }
        hiddenFramesByWorld.put(currentWorldId, Set.copyOf(currentWorldHiddenFrames));
    }

    private static void removeLegacyFile() {
        if (legacyFileRemoved) {
            return;
        }
        try {
            Files.deleteIfExists(DataUtils.getDataDir().resolve(LEGACY_FILE_NAME));
            legacyFileRemoved = true;
        } catch (IOException e) {
            LOGGER.warn("[BetterClient] Failed to remove leftover item frame visibility file", e);
        }
    }
}
