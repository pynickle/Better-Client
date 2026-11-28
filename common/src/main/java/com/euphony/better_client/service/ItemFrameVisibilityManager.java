package com.euphony.better_client.service;

import com.euphony.better_client.utils.mc.DataUtils;
import com.euphony.better_client.utils.mc.LevelUtils;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static com.euphony.better_client.BetterClient.LOGGER;

public class ItemFrameVisibilityManager {
    private static final Map<String, Set<BlockPos>> hiddenFramesByWorld = new HashMap<>();
    private static final Set<BlockPos> currentWorldHiddenFrames = ConcurrentHashMap.newKeySet();
    private static final String STORED_FILE_NAME = "item_frame_visibility.json";

    private static String currentWorldId = "";
    private static boolean storedFileDiscarded;

    private ItemFrameVisibilityManager() {
    }

    public static void clientLevelLoad(ClientLevel level) {
        discardStoredFile();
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

    private static void discardStoredFile() {
        if (storedFileDiscarded) {
            return;
        }
        storedFileDiscarded = true;
        try {
            Files.deleteIfExists(DataUtils.getDataDir().resolve(STORED_FILE_NAME));
        } catch (IOException e) {
            LOGGER.warn("[BetterClient] Failed to remove item frame visibility file", e);
        }
    }
}
