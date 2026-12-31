package com.euphony.better_client.service;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static com.euphony.better_client.service.BundlePanelSession.*;
import static org.junit.jupiter.api.Assertions.*;

class BundlePanelInputTrackerTest {
    private static final Item STONE = new Item("stone", "Stone", 64, true, false);
    private static final Item DIRT = new Item("dirt", "Dirt", 64, true, false);
    private static final Item BAG = new Item("bundle", "Bundle", 1, false, true);

    @Test
    void tracksKeyPressesRepeatsAndReleasesWithoutDoubleCounting() {
        BundlePanelInputTracker tracker = new BundlePanelInputTracker();
        assertFalse(tracker.anyHeld());

        tracker.onKeyPress(340); // LSHIFT
        tracker.onKeyPress(340); // repeat
        tracker.onKeyPress(340); // repeat
        assertTrue(tracker.anyHeld());
        assertEquals(1, tracker.heldKeyCount());

        tracker.onKeyRelease(340);
        assertFalse(tracker.anyHeld());
        assertEquals(0, tracker.heldKeyCount());

        // Releasing an untracked key or pressing unknown/non-positive keys is a safe no-op.
        tracker.onKeyRelease(340);
        tracker.onKeyRelease(99);
        tracker.onKeyPress(0);
        tracker.onKeyPress(-1);
        assertFalse(tracker.anyHeld());
    }

    @Test
    void staysHeldUntilAllOverlappingKeysAndMouseButtonsRelease() {
        BundlePanelInputTracker tracker = new BundlePanelInputTracker();

        for (int key = 1; key <= 12; key++) {
            tracker.onKeyPress(key);
        }
        assertEquals(12, tracker.heldKeyCount());
        tracker.onMousePress(0);
        tracker.onMousePress(1);
        tracker.onMousePress(0); // duplicate
        assertEquals(2, tracker.heldButtonCount());
        assertTrue(tracker.anyHeld());

        for (int key = 1; key <= 12; key++) {
            tracker.onKeyRelease(key);
        }
        assertEquals(0, tracker.heldKeyCount());
        assertTrue(tracker.anyHeld(), "Mouse buttons are still held");

        tracker.onMouseRelease(0);
        assertTrue(tracker.anyHeld(), "Right mouse button is still held");

        tracker.onMouseRelease(1);
        assertFalse(tracker.anyHeld());
    }

    @Test
    void scrollbarDragEndsWhenTheScreenMissesLeftReleaseEvenWithOtherInputsHeld() {
        BundlePanelInputTracker tracker = new BundlePanelInputTracker();
        tracker.onMousePress(0);
        tracker.onMousePress(1);
        assertTrue(tracker.isMouseHeld(0));

        // A loading overlay can swallow the screen release after the raw callback.
        tracker.onMouseRelease(0);
        assertFalse(tracker.isMouseHeld(0));
        assertTrue(tracker.anyHeld());

        tracker.onMousePress(0);
        tracker.reconcileButtons(button -> button == 1);
        assertFalse(tracker.isMouseHeld(0));
        assertTrue(tracker.isMouseHeld(1));

        tracker.onMousePress(0);
        tracker.onWindowFocusChanged(false);
        assertFalse(tracker.isMouseHeld(0));
        assertFalse(tracker.anyHeld());
    }

    @Test
    void windowBlurAndClearReleaseAllTrackedInputs() {
        BundlePanelInputTracker tracker = new BundlePanelInputTracker();
        tracker.onKeyPress(340);
        tracker.onKeyPress(341);
        tracker.onMousePress(0);
        assertTrue(tracker.anyHeld());

        tracker.onWindowFocusChanged(true);
        assertTrue(tracker.anyHeld());

        tracker.onWindowFocusChanged(false);
        assertFalse(tracker.anyHeld());
        assertEquals(0, tracker.heldKeyCount());
        assertEquals(0, tracker.heldButtonCount());

        tracker.onWindowFocusChanged(true);
        assertFalse(tracker.anyHeld());
    }

    @Test
    void reconcileSkipsIdlePollingAndChecksOnlyTrackedInputs() {
        BundlePanelInputTracker tracker = new BundlePanelInputTracker();
        AtomicInteger keyPolls = new AtomicInteger();
        AtomicInteger buttonPolls = new AtomicInteger();

        // Zero probes when idle.
        tracker.reconcileKeys(key -> {
            keyPolls.incrementAndGet();
            return true;
        });
        tracker.reconcileButtons(button -> {
            buttonPolls.incrementAndGet();
            return true;
        });
        assertEquals(0, keyPolls.get());
        assertEquals(0, buttonPolls.get());

        // Only tracked keys and buttons are checked; dropped release events self-heal.
        tracker.onKeyPress(340); // LSHIFT
        tracker.onKeyPress(32);  // SPACE
        tracker.onMousePress(0); // LEFT
        tracker.onMousePress(1); // RIGHT

        Set<Integer> polledKeys = new HashSet<>();
        tracker.reconcileKeys(key -> {
            keyPolls.incrementAndGet();
            polledKeys.add(key);
            return key == 340;
        });
        assertEquals(2, keyPolls.get());
        assertEquals(Set.of(340, 32), polledKeys);
        assertEquals(1, tracker.heldKeyCount());

        Set<Integer> polledButtons = new HashSet<>();
        tracker.reconcileButtons(button -> {
            buttonPolls.incrementAndGet();
            polledButtons.add(button);
            return false;
        });
        assertEquals(2, buttonPolls.get());
        assertEquals(Set.of(0, 1), polledButtons);
        assertFalse(tracker.hasHeldButtons());
        assertTrue(tracker.anyHeld());

        tracker.reconcileKeys(key -> false);
        assertFalse(tracker.anyHeld());
    }

    @Test
    void syncKeysSynchronizesModifiersOnFocusGainWithoutFullScan() {
        BundlePanelInputTracker tracker = new BundlePanelInputTracker();
        int[] modifiers = {340, 344, 341, 345, 342, 346};
        AtomicInteger polls = new AtomicInteger();

        tracker.syncKeys(modifiers, key -> {
            polls.incrementAndGet();
            return key == 340;
        });
        assertEquals(modifiers.length, polls.get());
        assertTrue(tracker.anyHeld());
        assertEquals(1, tracker.heldKeyCount());

        tracker.syncKeys(modifiers, key -> false);
        assertFalse(tracker.anyHeld());
    }

    @Test
    void trackerPreservesMergedAndGroupedStabilityDuringHeldInputsAndActiveTransfers() {
        BundlePanelInputTracker tracker = new BundlePanelInputTracker();
        SimpleMenu menu = new SimpleMenu(List.of(
                bag(36, 0, List.of(new Stack(STONE, 1), new Stack(DIRT, 5))),
                bag(37, 1, List.of(new Stack(STONE, 12))),
                new Slot(9, Region.MAIN, 9, Stack.EMPTY, List.of(), 64, -1)));
        BundlePanelSession session = new BundlePanelSession(menu, View.GROUPED, true);
        session.search("stone");

        List<Cell> initialCells = session.cells(2);
        assertEquals(36, initialCells.getFirst().bag().id());
        assertEquals(37, initialCells.get(4).bag().id());

        // Hold Shift + left mouse button and take the only matching item from bag 36.
        tracker.onKeyPress(340);
        tracker.onMousePress(0);
        session.inputHeld(tracker.anyHeld());
        session.interact(initialCells.get(2).entry().id(), 36, Gesture.LEFT, false, true);
        while (session.busy()) session.tick();

        // Release mouse button while Shift is still held -> group 36 stays in place with count 0.
        tracker.onMouseRelease(0);
        session.inputHeld(tracker.anyHeld());
        List<Cell> whileKeyHeld = session.cells(2);
        assertEquals(36, whileKeyHeld.getFirst().bag().id());
        assertEquals(0, whileKeyHeld.get(2).entry().count());
        assertEquals(37, whileKeyHeld.get(4).bag().id());

        // Queue a multi-tick transfer from bag 37, then lose window focus so tracker clears.
        for (int i = 0; i < 8; i++) {
            session.interact(whileKeyHeld.get(6).entry().id(), 37, Gesture.WHEEL_DOWN, false, true);
        }
        tracker.onWindowFocusChanged(false);
        session.inputHeld(tracker.anyHeld());
        session.tick();
        assertTrue(session.busy(), "Queued transfer should span more than one tick");

        // Even with inputHeld == false, busy() keeps the depleted group in place until done.
        List<Cell> whileBusy = session.cells(2);
        assertEquals(36, whileBusy.getFirst().bag().id());
        assertEquals(37, whileBusy.get(4).bag().id());

        while (session.busy()) session.tick();
        List<Cell> compacted = session.cells(2);
        assertEquals(4, compacted.size());
        assertEquals(37, compacted.getFirst().bag().id());
        assertEquals(4, compacted.get(2).entry().count());
    }

    private static Slot bag(int id, int pos, List<Stack> contents) {
        return new Slot(id, Region.HOTBAR, pos, new Stack(BAG, 1), contents, 64, -1);
    }

    private static final class SimpleMenu implements MenuAdapter {
        private Snapshot snapshot;

        SimpleMenu(List<Slot> slots) {
            snapshot = new Snapshot(1, 0, true, Stack.EMPTY, slots);
        }

        @Override
        public Snapshot read() {
            return snapshot;
        }

        @Override
        public void select(int slotId, int index) {
            Slot s = slot(slotId);
            replace(new Slot(s.id(), s.region(), s.position(), s.stack(), s.contents(), s.limit(), index), snapshot.cursor());
        }

        @Override
        public void click(int slotId, int button) {
            Slot s = slot(slotId);
            Stack cursor = snapshot.cursor();
            List<Stack> contents = new ArrayList<>(s.contents());
            Stack stored = s.stack();
            if (s.bag() && cursor.empty() && button == 1) {
                if (!contents.isEmpty()) cursor = contents.remove(s.selected() < 0 ? 0 : s.selected());
            } else if (s.bag() && !cursor.empty() && button == 0) {
                contents.addFirst(cursor);
                cursor = Stack.EMPTY;
            } else if (!cursor.empty()) {
                int amount = button == 0 ? cursor.count() : 1;
                stored = new Stack(cursor.item(), stored.count() + amount);
                cursor = cursor.count() == amount ? Stack.EMPTY : new Stack(cursor.item(), cursor.count() - amount);
            }
            replace(new Slot(s.id(), s.region(), s.position(), stored, contents, s.limit(), -1), cursor);
        }

        @Override
        public int capacity(int slotId, Item item) {
            return 64;
        }

        private Slot slot(int id) {
            return snapshot.slots().stream().filter(s -> s.id() == id).findFirst().orElseThrow();
        }

        private void replace(Slot updated, Stack cursor) {
            List<Slot> next = new ArrayList<>(snapshot.slots());
            next.replaceAll(s -> s.id() == updated.id() ? updated : s);
            snapshot = new Snapshot(snapshot.menu(), snapshot.revision(), snapshot.valid(), cursor, next);
        }
    }
}
