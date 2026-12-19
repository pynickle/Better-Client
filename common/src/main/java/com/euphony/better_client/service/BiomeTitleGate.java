package com.euphony.better_client.service;

/**
 * Decides whether a biome change is allowed to start a title.
 * Sky-cover detection stays with the caller; this only applies the config rules.
 */
public final class BiomeTitleGate {
    private BiomeTitleGate() {
    }

    /**
     * @param allowUnderground titles may start while solid terrain blocks the sky
     * @param coveredFromSky  solid terrain, other than leaves and fluids, blocks the sky
     * @param caveBiome       the biome is tagged as a cave and should still announce underground
     */
    public static boolean blockedByCover(boolean allowUnderground, boolean coveredFromSky, boolean caveBiome) {
        return coveredFromSky && !allowUnderground && !caveBiome;
    }
}
