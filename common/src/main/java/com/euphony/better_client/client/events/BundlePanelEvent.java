package com.euphony.better_client.client.events;

import com.euphony.better_client.screen.BundlePanelScreen;
import com.euphony.better_client.service.BundlePanelInputTracker;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.lwjgl.glfw.GLFW;

import static com.euphony.better_client.BetterClient.config;

/** Both loaders share the survival-screen hooks and the same panel session. */
public final class BundlePanelEvent {
    private static final int[] MODIFIER_KEYS = {
            InputConstants.KEY_LSHIFT,
            InputConstants.KEY_RSHIFT,
            InputConstants.KEY_LCONTROL,
            InputConstants.KEY_RCONTROL,
            InputConstants.KEY_LALT,
            InputConstants.KEY_RALT
    };

    private static InventoryScreen owner;
    private static BundlePanelScreen panel;

    private BundlePanelEvent() {}

    public static BundlePanelScreen panel(Screen screen) {
        if (!(screen instanceof InventoryScreen inventory) || !config.enableBundlePanel) {
            if (screen == owner && panel != null) close(screen);
            return null;
        }
        if (owner != inventory) {
            if (panel != null) panel.close();
            owner = inventory;
            panel = new BundlePanelScreen(inventory);
        }
        return panel;
    }

    public static void close(Screen screen) {
        if (screen != owner) return;
        panel.close();
        panel = null;
        owner = null;
    }

    public static void onKeyInput(int action, int key) {
        if (key < GLFW.GLFW_KEY_SPACE || key > GLFW.GLFW_KEY_LAST) return;
        if (action == InputConstants.RELEASE) {
            BundlePanelInputTracker.CLIENT.onKeyRelease(key);
        } else if (action == InputConstants.PRESS || action == InputConstants.REPEAT) {
            BundlePanelInputTracker.CLIENT.onKeyPress(key);
        }
    }

    public static void onMouseButtonInput(int action, int button) {
        if (button < GLFW.GLFW_MOUSE_BUTTON_1 || button > GLFW.GLFW_MOUSE_BUTTON_LAST) return;
        if (action == InputConstants.PRESS) {
            BundlePanelInputTracker.CLIENT.onMousePress(button);
        } else if (action == InputConstants.RELEASE) {
            BundlePanelInputTracker.CLIENT.onMouseRelease(button);
        }
    }

    public static void onWindowFocusChanged(long window, boolean focused) {
        BundlePanelInputTracker.CLIENT.onWindowFocusChanged(focused);
        if (focused) {
            BundlePanelInputTracker.CLIENT.syncKeys(
                    MODIFIER_KEYS, key -> GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS);
        }
    }

    public static void clearHeldInput() {
        BundlePanelInputTracker.CLIENT.clear();
    }

    public static boolean isAnyInputHeld() {
        return BundlePanelInputTracker.CLIENT.anyHeld();
    }

    public static void reconcileHeldInput(long window, boolean windowActive) {
        if (!windowActive) {
            BundlePanelInputTracker.CLIENT.clear();
            return;
        }
        if (BundlePanelInputTracker.CLIENT.hasHeldKeys()) {
            BundlePanelInputTracker.CLIENT.reconcileKeys(key -> GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS);
        }
        if (BundlePanelInputTracker.CLIENT.hasHeldButtons()) {
            BundlePanelInputTracker.CLIENT.reconcileButtons(button -> GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS);
        }
    }
}
