package com.euphony.better_client.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BiomeTitleGateTest {
    @Test
    void openSkyStartsASurfaceTitle() {
        assertFalse(BiomeTitleGate.blockedByCover(false, false, false));
    }

    @Test
    void solidCoverBlocksSurfaceBiomesUntilUndergroundUpdatesAreEnabled() {
        assertTrue(BiomeTitleGate.blockedByCover(false, true, false));
        assertFalse(BiomeTitleGate.blockedByCover(true, true, false));
    }

    @Test
    void caveBiomesStartWhileCovered() {
        assertFalse(BiomeTitleGate.blockedByCover(false, true, true));
        assertFalse(BiomeTitleGate.blockedByCover(true, true, true));
    }
}
