package com.euphony.better_client.service;

import java.util.Arrays;
import java.util.function.IntPredicate;

/**
 * Event-driven tracker for currently held keyboard keys and mouse buttons.
 * Replaces per-frame full native keyboard buffer scanning with O(1) queries
 * while supporting sparse tick-rate self-healing reconciliation of only tracked inputs.
 */
public final class BundlePanelInputTracker {
    public static final BundlePanelInputTracker CLIENT = new BundlePanelInputTracker();

    private int[] heldKeys = new int[8];
    private int heldKeyCount;
    private int[] heldButtons = new int[4];
    private int heldButtonCount;

    public BundlePanelInputTracker() {}

    public void onKeyPress(int key) {
        if (key <= 0) return;
        for (int i = 0; i < heldKeyCount; i++) {
            if (heldKeys[i] == key) return;
        }
        if (heldKeyCount == heldKeys.length) {
            heldKeys = Arrays.copyOf(heldKeys, heldKeys.length * 2);
        }
        heldKeys[heldKeyCount++] = key;
    }

    public void onKeyRelease(int key) {
        if (key <= 0) return;
        for (int i = 0; i < heldKeyCount; i++) {
            if (heldKeys[i] == key) {
                heldKeys[i] = heldKeys[--heldKeyCount];
                return;
            }
        }
    }

    public void onMousePress(int button) {
        if (button <= 0) return;
        for (int i = 0; i < heldButtonCount; i++) {
            if (heldButtons[i] == button) return;
        }
        if (heldButtonCount == heldButtons.length) {
            heldButtons = Arrays.copyOf(heldButtons, heldButtons.length * 2);
        }
        heldButtons[heldButtonCount++] = button;
    }

    public void onMouseRelease(int button) {
        if (button <= 0) return;
        for (int i = 0; i < heldButtonCount; i++) {
            if (heldButtons[i] == button) {
                heldButtons[i] = heldButtons[--heldButtonCount];
                return;
            }
        }
    }

    public void onWindowFocusChanged(boolean focused) {
        if (!focused) clear();
    }

    public void clear() {
        heldKeyCount = 0;
        heldButtonCount = 0;
    }

    public void clearKeys() {
        heldKeyCount = 0;
    }

    public void clearButtons() {
        heldButtonCount = 0;
    }

    public boolean anyHeld() {
        return heldKeyCount > 0 || heldButtonCount > 0;
    }

    public boolean hasHeldKeys() {
        return heldKeyCount > 0;
    }

    public boolean hasHeldButtons() {
        return heldButtonCount > 0;
    }

    public int heldKeyCount() {
        return heldKeyCount;
    }

    public int heldButtonCount() {
        return heldButtonCount;
    }

    /**
     * Reconciles only currently tracked keys against live state; performs zero probes when idle.
     */
    public void reconcileKeys(IntPredicate isKeyDown) {
        if (heldKeyCount == 0) return;
        for (int i = heldKeyCount - 1; i >= 0; i--) {
            if (!isKeyDown.test(heldKeys[i])) {
                heldKeys[i] = heldKeys[--heldKeyCount];
            }
        }
    }

    /**
     * Reconciles only currently tracked mouse buttons against live state; performs zero probes when idle.
     */
    public void reconcileButtons(IntPredicate isButtonDown) {
        if (heldButtonCount == 0) return;
        for (int i = heldButtonCount - 1; i >= 0; i--) {
            if (!isButtonDown.test(heldButtons[i])) {
                heldButtons[i] = heldButtons[--heldButtonCount];
            }
        }
    }

    /**
     * Synchronizes a fixed set of modifier keys (for example on window focus gain).
     */
    public void syncKeys(int[] keys, IntPredicate isKeyDown) {
        for (int key : keys) {
            if (isKeyDown.test(key)) {
                onKeyPress(key);
            } else {
                onKeyRelease(key);
            }
        }
    }
}
