package com.euphony.better_client.client.events;

import com.euphony.better_client.screen.BundlePanelScreen;
import com.euphony.better_client.service.BundlePanelInputTracker;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLMouse;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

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
        if (key <= 0
                || key == InputConstants.KEY_CAPSLOCK
                || key == InputConstants.KEY_NUMLOCK
                || key == InputConstants.KEY_SCROLLLOCK) {
            return;
        }
        if (action == InputConstants.RELEASE) {
            BundlePanelInputTracker.CLIENT.onKeyRelease(key);
        } else if (action == InputConstants.PRESS || action == InputConstants.REPEAT) {
            BundlePanelInputTracker.CLIENT.onKeyPress(key);
        }
    }

    public static void onMouseButtonInput(int action, int button) {
        if (action == InputConstants.PRESS) {
            BundlePanelInputTracker.CLIENT.onMousePress(button);
        } else if (action == InputConstants.RELEASE) {
            BundlePanelInputTracker.CLIENT.onMouseRelease(button);
        }
    }

    public static void onWindowFocusChanged(boolean focused) {
        BundlePanelInputTracker.CLIENT.onWindowFocusChanged(focused);
        if (focused) {
            ByteBuffer keys = SDLKeyboard.SDL_GetKeyboardState();
            if (keys != null) {
                int limit = keys.limit();
                BundlePanelInputTracker.CLIENT.syncKeys(
                        MODIFIER_KEYS, key -> key >= 0 && key < limit && keys.get(key) != 0);
            }
        }
    }

    public static void clearHeldInput() {
        BundlePanelInputTracker.CLIENT.clear();
    }

    public static boolean isAnyInputHeld(boolean windowActive) {
        if (!windowActive) {
            BundlePanelInputTracker.CLIENT.clear();
            return false;
        }
        return BundlePanelInputTracker.CLIENT.anyHeld();
    }

    public static void reconcileHeldInput(boolean windowActive) {
        if (!windowActive) {
            BundlePanelInputTracker.CLIENT.clear();
            return;
        }
        if (BundlePanelInputTracker.CLIENT.hasHeldKeys()) {
            ByteBuffer keys = SDLKeyboard.SDL_GetKeyboardState();
            if (keys == null) {
                BundlePanelInputTracker.CLIENT.clearKeys();
            } else {
                int limit = keys.limit();
                BundlePanelInputTracker.CLIENT.reconcileKeys(
                        key -> key >= 0 && key < limit && keys.get(key) != 0);
            }
        }
        if (BundlePanelInputTracker.CLIENT.hasHeldButtons()) {
            int state = SDLMouse.SDL_GetMouseState((FloatBuffer) null, (FloatBuffer) null);
            if (state == 0) {
                BundlePanelInputTracker.CLIENT.clearButtons();
            } else {
                BundlePanelInputTracker.CLIENT.reconcileButtons(
                        button -> button >= 1 && button <= 31 && (state & (1 << (button - 1))) != 0);
            }
        }
    }
}
