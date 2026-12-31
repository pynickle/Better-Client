package com.euphony.better_client.service;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;

/** The common boundary for the panel's projection and vanilla menu transactions. */
public final class BundlePanelSession {
    public enum View { MERGED, GROUPED }
    public enum Region { MAIN, HOTBAR, OFFHAND, OTHER }
    public enum Gesture { LEFT, RIGHT, WHEEL_UP, WHEEL_DOWN }
    public enum Failure { NONE, BUSY, CURSOR, NO_SPACE, TEMPORARY_SLOT, CHANGED, UNAVAILABLE, EXPLICIT_TARGET }
    public record Outcome(int moved, Failure failure) {}
    public enum Placement { LEFT, RIGHT, SWITCH }
    public record LayoutInput(int screenWidth, int screenHeight, int inventoryLeft, int inventoryTop,
                              int inventoryWidth, boolean recipeBook, int effectsWidth) {}
    public record Layout(Placement placement, int x, int y, int width, int height) {
        public boolean contains(double px, double py) { return px >= x && py >= y && px < x + width && py < y + height; }
    }
    public record Item(Object key, String name, int maxStack, boolean stackable, boolean bundle) {}
    public record Stack(Item item, int count) {
        public static final Stack EMPTY = new Stack(null, 0);
        public boolean empty() { return count == 0; }
    }
    public record Slot(int id, Region region, int position, Stack stack, List<Stack> contents,
                       int limit, int selected) {
        public Slot { contents = List.copyOf(contents); }
        public boolean bag() { return !stack.empty() && stack.item().bundle(); }
    }
    public record Snapshot(int menu, long revision, boolean valid, Stack cursor, List<Slot> slots) {
        public Snapshot { slots = List.copyOf(slots); }
    }
    public record EntryId(Object key, int bag, int occurrence) {}
    public record Entry(EntryId id, Item item, int count, int bag) {}
    /** A virtual slot or a full-width group heading, including temporary empty positions. */
    public record Cell(Entry entry, Slot bag, int owner, boolean header) {}
    public record State(Snapshot inventory, List<Slot> bags, List<Entry> entries, View view, boolean expanded) {}
    public interface MenuAdapter {
        Snapshot read();
        void select(int slot, int index);
        void click(int slot, int button);
        int capacity(int slot, Item item);
    }

    private static final int PANEL_WIDTH = 149;
    private static final int PANEL_GAP = 4;
    private static final int MAX_CLICKS_PER_TICK = 10;
    private record Step(boolean click, Runnable action) {}

    private final MenuAdapter menu;
    private View view;
    private boolean expanded;
    private String search = "";
    private boolean inputHeld;
    private record StateCache(Snapshot snapshot, View view, boolean expanded, boolean held, State state) {}
    private record CellsCache(int columns, State state, boolean held) {}
    private List<Entry> visible = List.of();
    private List<Cell> visibleCells = List.of();
    private int cellColumns;
    private StateCache stateCache;
    private CellsCache cellsCache;
    private final Deque<Step> steps = new ArrayDeque<>();
    private final Set<Integer> guardedSlots = new LinkedHashSet<>();
    private Snapshot expected;
    private Item transferItem;
    private EntryId transferEntry;
    private int remaining;
    private int moved;
    private int temporary = -1;
    private int secondaryTemporary = -1;
    private int tickClicks;
    private boolean active;
    private boolean intoMain;
    private enum Mode { EXTRACT, DEPOSIT_CURSOR, DEPOSIT_MAIN }
    private Mode mode;
    private int target = -1;
    private Outcome outcome = new Outcome(0, Failure.NONE);
    private record Intent(EntryId entry, int target, Gesture gesture, boolean control, boolean shift) {}
    private final Deque<Intent> pending = new ArrayDeque<>();
    private int sourceBag = -1;
    private int nestingTarget = -1;
    private int depositSource = -1;

    public BundlePanelSession(MenuAdapter menu, View view, boolean expanded) {
        this.menu = menu;
        this.view = view == null ? View.MERGED : view;
        this.expanded = expanded;
    }

    public void view(View value) {
        view = value == null ? View.MERGED : value;
        resetProjection();
    }
    public View toggleView() {
        cancel();
        outcome = new Outcome(0, Failure.NONE);
        view(view == View.MERGED ? View.GROUPED : View.MERGED);
        return view;
    }
    public void expanded(boolean value) { expanded = value; }
    public void search(String value) {
        search = value.toLowerCase(Locale.ROOT);
        resetProjection();
    }
    private void resetProjection() {
        visible = List.of();
        visibleCells = List.of();
        stateCache = null;
        cellsCache = null;
    }
    public void inputHeld(boolean value) { inputHeld = value; }
    public boolean busy() { return active || !pending.isEmpty(); }
    public Outcome outcome() { return outcome; }
    public int inventoryLeft(LayoutInput input, boolean expanded) {
        return inventoryLeft(input.screenWidth(), input.inventoryLeft(), input.inventoryWidth(),
                input.recipeBook(), input.effectsWidth() > 0, expanded);
    }
    public int inventoryLeft(int screenWidth, int inventoryLeft, int inventoryWidth,
                             boolean recipeBook, boolean hasEffects, boolean expanded) {
        int total = PANEL_WIDTH + PANEL_GAP + inventoryWidth + (hasEffects ? 34 : 0);
        if (!expanded || recipeBook || total + 8 > screenWidth) return inventoryLeft;
        return (screenWidth - total) / 2 + PANEL_WIDTH + PANEL_GAP;
    }
    public boolean fitsLeft(int screenWidth, int inventoryLeft, boolean recipeBook) {
        int width = Math.min(PANEL_WIDTH, Math.max(1, screenWidth - 8));
        return !recipeBook && inventoryLeft - width - PANEL_GAP >= 4;
    }
    public Layout layout(LayoutInput input) {
        return layout(input.screenWidth(), input.screenHeight(), input.inventoryLeft(), input.inventoryTop(),
                input.inventoryWidth(), input.recipeBook(), input.effectsWidth());
    }
    public Layout layout(int screenWidth, int screenHeight, int inventoryLeft, int inventoryTop,
                         int inventoryWidth, boolean recipeBook, int effectsWidth) {
        int width = Math.min(PANEL_WIDTH, Math.max(1, screenWidth - 8));
        int height = Math.min(166, Math.max(1, screenHeight - 8));
        int y = Math.clamp(inventoryTop, 4, Math.max(4, screenHeight - height - 4));
        int left = inventoryLeft - width - PANEL_GAP;
        if (!recipeBook && left >= 4) return new Layout(Placement.LEFT, left, y, width, height);
        int right = inventoryLeft + inventoryWidth + PANEL_GAP + effectsWidth;
        if (right + width <= screenWidth - 4) return new Layout(Placement.RIGHT, right, y, width, height);
        width = Math.min(inventoryWidth, Math.max(1, screenWidth - 8));
        return new Layout(Placement.SWITCH, Math.clamp(inventoryLeft, 0, Math.max(0, screenWidth - width)), y, width, height);
    }

    public void interact(EntryId entryId, int targetBag, Gesture gesture, boolean control, boolean shift) {
        if (entryId == null && (shift || control || gesture == Gesture.WHEEL_UP || gesture == Gesture.WHEEL_DOWN)) {
            if (!busy()) outcome = new Outcome(0, Failure.NONE);
            return;
        }
        if (busy()) {
            // Grouped cells can target a queued deposit. A blank merged cell has no such target.
            if (entryId == null && view == View.MERGED && menu.read().cursor().empty()) return;
            pending.addLast(new Intent(entryId, targetBag, gesture, control, shift));
            return;
        }
        startInteraction(entryId, targetBag, gesture, control, shift);
    }

    private void startInteraction(EntryId entryId, int targetBag, Gesture gesture, boolean control, boolean shift) {
        outcome = new Outcome(0, Failure.NONE);
        boolean wheel = gesture == Gesture.WHEEL_UP || gesture == Gesture.WHEEL_DOWN;
        if (wheel && !shift) return;
        if (gesture == Gesture.RIGHT && (control || shift)) return;
        Snapshot snapshot = menu.read();
        boolean cursorDeposit = !snapshot.cursor().empty() && !shift && !control && !wheel;
        if (entryId == null && !cursorDeposit) return;
        Entry entry = entryId == null ? null : state(snapshot).entries().stream()
                .filter(e -> e.id().equals(entryId) && e.count() > 0).findFirst().orElse(null);
        target = view == View.GROUPED ? (targetBag >= 0 ? targetBag : entry == null ? -1 : entry.bag()) : -1;
        if (view == View.GROUPED && target < 0) { outcome = new Outcome(0, Failure.UNAVAILABLE); return; }
        if (cursorDeposit) {
            mode = Mode.DEPOSIT_CURSOR;
            transferItem = snapshot.cursor().item();
            if (transferItem.bundle() && target < 0) { outcome = new Outcome(0, Failure.EXPLICIT_TARGET); return; }
            begin(snapshot, gesture == Gesture.RIGHT ? 1 : snapshot.cursor().count());
            if (remaining < snapshot.cursor().count()) {
                temporary = emptyMain(snapshot);
                if (temporary < 0) complete(Failure.TEMPORARY_SLOT);
            }
            return;
        }
        if (entry == null) { outcome = new Outcome(0, Failure.UNAVAILABLE); return; }
        if (wheel && gesture == Gesture.WHEEL_UP) {
            if (!snapshot.cursor().empty()) { outcome = new Outcome(0, Failure.CURSOR); return; }
            if (entry.item().bundle()) { outcome = new Outcome(0, Failure.EXPLICIT_TARGET); return; }
            mode = Mode.DEPOSIT_MAIN;
            transferItem = entry.item();
            begin(snapshot, control ? transferItem.maxStack() : 1);
            return;
        }
        mode = Mode.EXTRACT;
        intoMain = shift;
        if (!snapshot.cursor().empty() && (shift || !control || gesture != Gesture.LEFT)) {
            outcome = new Outcome(0, Failure.CURSOR); return;
        }
        if (!snapshot.cursor().empty() && (!compatible(snapshot.cursor(), entry.item())
                || snapshot.cursor().count() >= entry.item().maxStack())) {
            outcome = new Outcome(0, Failure.CURSOR); return;
        }
        transferItem = entry.item();
        transferEntry = entry.id();
        remaining = Math.min(entry.count(), entry.item().maxStack());
        if (wheel) remaining = control ? remaining : 1;
        else if (gesture == Gesture.LEFT && control && shift) remaining = entry.count();
        else if (gesture == Gesture.LEFT && control) remaining = 1;
        else if (gesture == Gesture.RIGHT) remaining = (remaining + 1) / 2;
        begin(snapshot, remaining);
        Source source = source(snapshot);
        if (source == null) { complete(Failure.UNAVAILABLE); return; }
        if (intoMain) {
            remaining = Math.min(remaining, mainCapacity(snapshot, transferItem));
            if (remaining == 0) { complete(Failure.NO_SPACE); return; }
        } else if (!snapshot.cursor().empty() || source.stack().count() != remaining) {
            temporary = emptyMain(snapshot);
            if (temporary < 0) { complete(Failure.TEMPORARY_SLOT); return; }
            if (!snapshot.cursor().empty()) {
                int temp = temporary;
                stepClick(() -> click(temp, 0));
            }
        }
    }

    private void begin(Snapshot snapshot, int amount) {
        moved = 0;
        remaining = amount;
        expected = snapshot;
        guardedSlots.clear();
        temporary = -1;
        secondaryTemporary = -1;
        sourceBag = -1;
        nestingTarget = -1;
        depositSource = -1;
        active = snapshot.valid();
        outcome = new Outcome(0, active ? Failure.NONE : Failure.CHANGED);
    }

    private void stepClick(Runnable action) { steps.add(new Step(true, action)); }
    private void stepCheck(Runnable action) { steps.add(new Step(false, action)); }

    /** Execute up to MAX_CLICKS_PER_TICK ordinary menu clicks per tick; prediction guards each step. */
    public void tick() {
        tickClicks = 0;
        while (true) {
            if (!active) {
                if (pending.isEmpty()) return;
                Intent intent = pending.removeFirst();
                startInteraction(intent.entry(), intent.target(), intent.gesture(), intent.control(), intent.shift());
                if (!active) {
                    if (outcome.failure() != Failure.NONE) return;
                    continue;
                }
            }
            Snapshot current = menu.read();
            if (steps.isEmpty()) guardedSlots.clear();
            if (!matchesExpected(current)) { complete(Failure.CHANGED); return; }
            if (steps.isEmpty()) {
                if (remaining == 0) {
                    if (temporary >= 0 && !slot(current, temporary).stack().empty()) {
                        int temp = temporary;
                        stepClick(() -> click(temp, 0));
                        stepCheck(() -> complete(Failure.NONE));
                    } else {
                        complete(Failure.NONE);
                        continue;
                    }
                } else if (mode == Mode.EXTRACT) planExtraction(current);
                else planDeposit(current);
            }
            if (!active || steps.isEmpty()) continue;
            if (steps.peekFirst().click() && tickClicks >= MAX_CLICKS_PER_TICK) return;
            steps.removeFirst().action().run();
            if (active) expected = menu.read();
        }
    }

    private boolean matchesExpected(Snapshot current) {
        if (!current.valid() || current.menu() != expected.menu() || current.revision() != expected.revision()
                || !current.cursor().equals(expected.cursor())) return false;
        if (temporary >= 0 && !sameSlotContents(slot(current, temporary), slot(expected, temporary))) return false;
        if (secondaryTemporary >= 0 && !sameSlotContents(slot(current, secondaryTemporary), slot(expected, secondaryTemporary))) return false;
        if (target >= 0 && !sameSlotContents(slot(current, target), slot(expected, target))) return false;
        for (int id : guardedSlots) if (!sameSlotContents(slot(current, id), slot(expected, id))) return false;
        return true;
    }

    private static boolean sameSlotContents(Slot a, Slot b) {
        // Hover changes selection without changing ownership or contents; extraction reselects explicitly.
        return a.region() == b.region() && a.position() == b.position() && a.limit() == b.limit()
                && a.stack().equals(b.stack()) && a.contents().equals(b.contents());
    }

    private void planDeposit(Snapshot snapshot) {
        Slot source = mode == Mode.DEPOSIT_MAIN ? snapshot.slots().stream()
                .filter(s -> s.region() == Region.MAIN && !s.stack().empty()
                        && s.stack().item().key().equals(transferItem.key()) && !s.stack().item().bundle())
                .min(Comparator.comparingInt(Slot::position)).orElse(null) : null;
        if (mode == Mode.DEPOSIT_MAIN && source == null) { complete(Failure.NONE); return; }
        if (source != null) depositSource = source.id();
        Slot bag = bags(snapshot).stream().filter(s -> target < 0 || s.id() == target)
                .filter(s -> menu.capacity(s.id(), transferItem) > 0)
                .sorted(Comparator.comparing((Slot s) -> s.contents().stream().noneMatch(c -> compatible(c, transferItem)))
                        .thenComparing(Slot::region).thenComparingInt(Slot::position))
                .findFirst().orElse(null);
        if (bag == null) {
            if (moved > 0) remaining = 0;
            else complete(Failure.NO_SPACE);
            return;
        }
        guardedSlots.add(bag.id());
        if (source != null) guardedSlots.add(source.id());
        Stack carried = mode == Mode.DEPOSIT_MAIN ? source.stack() : snapshot.cursor();
        int bagCapacity = menu.capacity(bag.id(), transferItem);
        int amount = Math.min(remaining, Math.min(carried.count(), bagCapacity));
        if (amount <= 0) { complete(Failure.UNAVAILABLE); return; }
        if (transferItem.bundle()) {
            planNesting(snapshot, bag);
            return;
        }
        int leftover = carried.count() - amount;
        if (mode == Mode.DEPOSIT_MAIN) {
            stepClick(() -> click(source.id(), 0));
            if (leftover > 0 && amount == bagCapacity) {
                addDepositIntoBagStep(bag.id(), amount);
                stepClick(() -> { if (!menu.read().cursor().empty()) click(source.id(), 0); });
                stepCheck(() -> { if (!menu.read().cursor().empty()) complete(Failure.CHANGED); });
                return;
            }
            int aux = leftover > amount + 3 ? emptyMain(snapshot) : -1;
            if (aux >= 0) {
                temporary = aux;
                guardedSlots.add(aux);
                planStagedDeposit(aux, source.id(), bag.id(), amount);
                return;
            }
            for (int i = 0; i < leftover; i++) stepClick(() -> click(source.id(), 1));
            addDepositIntoBagStep(bag.id(), amount);
            return;
        }
        if (leftover > 0 && amount < bagCapacity && temporary >= 0) {
            int second = leftover > amount + 3 ? emptyMainExcluding(snapshot, temporary) : -1;
            if (second >= 0) {
                secondaryTemporary = second;
                guardedSlots.add(second);
                planStagedDeposit(second, temporary, bag.id(), amount);
                return;
            }
            int staging = temporary;
            for (int i = 0; i < leftover; i++) stepClick(() -> click(staging, 1));
        }
        addDepositIntoBagStep(bag.id(), amount);
    }

    private void planStagedDeposit(int batchSlot, int remainderSlot, int bagId, int amount) {
        for (int i = 0; i < amount; i++) stepClick(() -> click(batchSlot, 1));
        stepClick(() -> click(remainderSlot, 0));
        stepClick(() -> click(batchSlot, 0));
        addDepositIntoBagStep(bagId, amount);
    }

    private void addDepositIntoBagStep(int bagId, int amount) {
        stepClick(() -> {
            int before = menu.read().cursor().count();
            if (before == 0) { complete(Failure.CHANGED); return; }
            click(bagId, 0);
            int actual = before - menu.read().cursor().count();
            if (actual != amount) { complete(Failure.CHANGED); return; }
            moved += actual;
            remaining -= actual;
            outcome = new Outcome(moved, Failure.NONE);
        });
    }

    private void planNesting(Snapshot snapshot, Slot bag) {
        nestingTarget = bag.id();
        temporary = emptyMain(snapshot);
        if (temporary < 0) { complete(Failure.TEMPORARY_SLOT); return; }
        int temp = temporary;
        stepClick(() -> click(temp, 0));
        stepClick(() -> click(bag.id(), 0));
        // The TARGET must be carried: vanilla gives the carried bundle's insertion hook priority.
        stepClick(() -> click(temp, 0));
        stepClick(() -> {
            if (!slot(menu.read(), temp).stack().empty()) { complete(Failure.CHANGED); return; }
            click(bag.id(), 0);
            if (!menu.read().cursor().empty()) { complete(Failure.CHANGED); return; }
            moved++;
            remaining = 0;
            outcome = new Outcome(moved, Failure.NONE);
        });
    }

    private void planExtraction(Snapshot snapshot) {
        Source source = source(snapshot);
        if (source == null) { remaining = 0; return; }
        int sourceCount = source.stack().count();
        int amount = Math.min(remaining, sourceCount);
        sourceBag = source.bag();
        Slot destination = intoMain ? destination(snapshot, transferItem) : null;
        if (intoMain && destination == null) { remaining = 0; return; }
        guardedSlots.add(source.bag());
        if (destination != null) guardedSlots.add(destination.id());
        if (intoMain) amount = Math.min(amount, room(destination, transferItem));
        int delivered = amount;
        stepClick(() -> {
            Source live = source(menu.read());
            if (live == null || live.bag() != source.bag()) { complete(Failure.CHANGED); return; }
            menu.select(live.bag(), live.index());
            click(live.bag(), 1);
            Stack cursor = menu.read().cursor();
            if (cursor.empty() || !cursor.item().key().equals(transferItem.key())
                    || cursor.count() != live.stack().count()) complete(Failure.CHANGED);
        });
        if (temporary >= 0 || intoMain) {
            Slot targetSlot = intoMain ? destination : slot(snapshot, temporary);
            int temp = targetSlot.id();
            int targetRoom = room(targetSlot, transferItem);
            int halfDown = sourceCount / 2;
            if (delivered == sourceCount || delivered == targetRoom) {
                stepClick(() -> click(temp, 0));
            } else if (targetSlot.stack().empty() && sourceCount >= 6 && delivered >= halfDown) {
                stepClick(() -> click(temp, 0));
                stepClick(() -> click(temp, 1));
                for (int i = 0; i < delivered - halfDown; i++) stepClick(() -> click(temp, 1));
            } else {
                for (int i = 0; i < delivered; i++) stepClick(() -> click(temp, 1));
            }
            stepClick(() -> { if (!menu.read().cursor().empty()) click(source.bag(), 0); });
            stepCheck(() -> { if (!menu.read().cursor().empty()) complete(Failure.CHANGED); });
        }
        stepCheck(() -> { moved += delivered; remaining -= delivered; outcome = new Outcome(moved, Failure.NONE); });
    }

    private record Source(int bag, int index, Stack stack) {}
    private Source source(Snapshot snapshot) {
        for (Slot bag : bags(snapshot)) {
            if (transferEntry.bag() >= 0 && transferEntry.bag() != bag.id()) continue;
            int occurrence = 0;
            for (int i = 0; i < bag.contents().size(); i++) {
                Stack stack = bag.contents().get(i);
                if (!stack.item().key().equals(transferItem.key())) continue;
                occurrence++;
                if (!transferItem.stackable() && occurrence != transferEntry.occurrence()) continue;
                return new Source(bag.id(), i, stack);
            }
        }
        return null;
    }

    private static Slot slot(Snapshot snapshot, int id) {
        return snapshot.slots().stream().filter(s -> s.id() == id).findFirst().orElseThrow();
    }
    private static int emptyMain(Snapshot snapshot) {
        return emptyMainExcluding(snapshot, -1);
    }
    private static int emptyMainExcluding(Snapshot snapshot, int excludedId) {
        return snapshot.slots().stream().filter(s -> s.region() == Region.MAIN && s.id() != excludedId && s.stack().empty())
                .min(Comparator.comparingInt(Slot::position)).map(Slot::id).orElse(-1);
    }
    private static boolean compatible(Stack stack, Item item) {
        return !stack.empty() && item.stackable() && stack.item().stackable() && stack.item().key().equals(item.key());
    }
    private static int room(Slot slot, Item item) {
        if (!slot.stack().empty() && (!compatible(slot.stack(), item) || item.bundle())) return 0;
        return Math.max(0, Math.min(slot.limit(), item.maxStack()) - slot.stack().count());
    }
    private static int mainCapacity(Snapshot snapshot, Item item) {
        return snapshot.slots().stream().filter(s -> s.region() == Region.MAIN).mapToInt(s -> room(s, item)).sum();
    }
    private static Slot destination(Snapshot snapshot, Item item) {
        return snapshot.slots().stream().filter(s -> s.region() == Region.MAIN && room(s, item) > 0)
                .sorted(Comparator.comparing((Slot s) -> s.stack().empty()).thenComparingInt(Slot::position))
                .findFirst().orElse(null);
    }
    private void click(int id, int button) { tickClicks++; menu.click(id, button); }
    private void complete(Failure failure) {
        if (failure != Failure.NONE) {
            pending.clear();
            recoverTransient();
        }
        outcome = new Outcome(moved, failure);
        active = false;
        steps.clear();
        temporary = -1;
        secondaryTemporary = -1;
    }

    public void cancel() { pending.clear(); if (active) complete(Failure.CHANGED); }

    private void recoverTransient() {
        Snapshot current = menu.read();
        if (expected == null || !current.valid() || current.menu() != expected.menu()) return;
        if (mode == Mode.EXTRACT && intoMain && sourceBag >= 0 && !current.cursor().empty()
                && !current.cursor().item().bundle() && current.cursor().equals(expected.cursor())
                && sameSlotContents(slot(current, sourceBag), slot(expected, sourceBag)) && slot(current, sourceBag).bag()
                && menu.capacity(sourceBag, current.cursor().item()) >= current.cursor().count()) {
            click(sourceBag, 0);
        } else if (mode == Mode.DEPOSIT_MAIN && depositSource >= 0) {
            if (!current.cursor().empty() && current.cursor().equals(expected.cursor())
                    && slot(current, depositSource).stack().equals(slot(expected, depositSource).stack())
                    && room(slot(current, depositSource), current.cursor().item()) >= current.cursor().count()) {
                click(depositSource, 0);
                current = menu.read();
            }
            if (temporary >= 0 && current.valid() && current.cursor().empty()
                    && !slot(current, temporary).stack().empty()
                    && slot(current, temporary).stack().equals(slot(expected, temporary).stack())) {
                click(temporary, 0);
                current = menu.read();
                if (current.valid() && !current.cursor().empty()
                        && room(slot(current, depositSource), current.cursor().item()) >= current.cursor().count()) {
                    click(depositSource, 0);
                }
            }
            return;
        }
        boolean recoveredSecondary = false;
        if (secondaryTemporary >= 0) {
            current = menu.read();
            Slot second = slot(current, secondaryTemporary);
            if (!second.stack().empty() && second.stack().equals(slot(expected, secondaryTemporary).stack())) {
                if (!current.cursor().empty() && current.cursor().equals(expected.cursor())
                        && compatible(second.stack(), current.cursor().item())
                        && room(second, current.cursor().item()) >= current.cursor().count()) {
                    click(secondaryTemporary, 0);
                    current = menu.read();
                }
                if (current.valid() && current.cursor().empty() && !slot(current, secondaryTemporary).stack().empty()) {
                    click(secondaryTemporary, 0);
                    recoveredSecondary = true;
                }
            }
        }
        if (temporary < 0) return;
        current = menu.read();
        Slot temp = slot(current, temporary);
        if (!temp.stack().equals(slot(expected, temporary).stack())) return;
        if (nestingTarget >= 0 && !current.cursor().empty() && current.cursor().item().bundle()
                && current.cursor().equals(expected.cursor())
                && slot(current, nestingTarget).stack().empty() && slot(expected, nestingTarget).stack().empty()) {
            click(nestingTarget, 0);
        } else if (sourceBag >= 0 && !current.cursor().empty() && !current.cursor().item().bundle()
                && current.cursor().equals(expected.cursor()) && slot(current, sourceBag).bag()
                && sameSlotContents(slot(current, sourceBag), slot(expected, sourceBag))
                && menu.capacity(sourceBag, current.cursor().item()) >= current.cursor().count() && !temp.stack().empty()) {
            click(sourceBag, 0);
        }
        current = menu.read();
        if (current.valid() && !current.cursor().empty()
                && (recoveredSecondary || current.cursor().equals(expected.cursor()))
                && compatible(slot(current, temporary).stack(), current.cursor().item())
                && room(slot(current, temporary), current.cursor().item()) >= current.cursor().count()) {
            click(temporary, 0);
            current = menu.read();
        }
        if (current.valid() && current.cursor().empty() && !slot(current, temporary).stack().empty()) click(temporary, 0);
    }

    public State state() {
        return state(menu.read());
    }

    private State state(Snapshot snapshot) {
        boolean held = inputHeld || busy();
        if (stateCache != null && stateCache.snapshot() == snapshot
                && stateCache.view() == view && stateCache.expanded() == expanded
                && stateCache.held() == held) {
            return stateCache.state();
        }
        List<Slot> bags = bags(snapshot);
        Map<EntryId, Entry> entries = new LinkedHashMap<>();
        for (Slot bag : bags) {
            Map<Object, Integer> occurrences = new LinkedHashMap<>();
            for (Stack stack : bag.contents()) {
                Item item = stack.item();
                if (!search.isEmpty() && !item.name().toLowerCase(Locale.ROOT).contains(search)) continue;
                int source = view == View.MERGED && item.stackable() ? -1 : bag.id();
                int occurrence = item.stackable() ? 0 : occurrences.merge(item.key(), 1, Integer::sum);
                EntryId id = new EntryId(item.key(), source, occurrence);
                Entry previous = entries.get(id);
                entries.put(id, new Entry(id, item, stack.count() + (previous == null ? 0 : previous.count()), source));
            }
        }
        List<Entry> fresh = new ArrayList<>(entries.values());
        if (view == View.MERGED) fresh.sort(Comparator.comparing((Entry e) -> e.item().name())
                .thenComparing(e -> e.item().key().toString()).thenComparingInt(e -> e.id().bag())
                .thenComparingInt(e -> e.id().occurrence()));
        if (!visible.isEmpty()) {
            List<Entry> stable = new ArrayList<>();
            for (Entry old : visible) {
                Entry current = entries.remove(old.id());
                if (current != null) stable.add(current);
                else if (held) stable.add(new Entry(old.id(), old.item(), 0, old.bag()));
            }
            for (Entry entry : fresh) if (entries.containsKey(entry.id())) stable.add(entry);
            visible = List.copyOf(stable);
        } else visible = List.copyOf(fresh);
        State result = new State(snapshot, bags, visible, view, expanded);
        stateCache = new StateCache(snapshot, view, expanded, held, result);
        return result;
    }

    /** Keep occupied cells in place during input; append discoveries and compact only when idle. */
    public List<Cell> cells(int columns) {
        return cells(columns, state());
    }

    /** Same as {@link #cells(int)} but reuses an already-computed {@link State} for this frame. */
    public List<Cell> cells(int columns, State state) {
        if (columns < 1) throw new IllegalArgumentException("columns must be positive");
        boolean held = inputHeld || busy();
        if (cellsCache != null && cellsCache.columns() == columns && cellsCache.state() == state && cellsCache.held() == held) {
            return visibleCells;
        }
        if (cellColumns != columns) { visibleCells = List.of(); cellColumns = columns; }
        List<Cell> next = new ArrayList<>();
        if (view == View.MERGED) {
            for (Entry entry : state.entries()) next.add(new Cell(entry, null, -1, false));
        } else {
            Map<Integer, Slot> bags = new LinkedHashMap<>();
            for (Slot bag : state.bags()) bags.put(bag.id(), bag);
            Map<EntryId, Entry> entries = new LinkedHashMap<>();
            for (Entry entry : state.entries()) entries.put(entry.id(), entry);
            Set<Integer> order = new LinkedHashSet<>();
            for (Cell old : visibleCells) if (bags.containsKey(old.owner())) order.add(old.owner());
            order.addAll(bags.keySet());
            Set<Integer> shownBags = new LinkedHashSet<>();
            if (held) {
                for (int index = 0; index < visibleCells.size(); index++) {
                    Cell old = visibleCells.get(index);
                    Slot bag = bags.get(old.owner());
                    Entry entry = old.entry() == null ? null : entries.remove(old.entry().id());
                    next.add(new Cell(entry, old.header() && index % columns == 0 ? bag : null, old.owner(), old.header()));
                    shownBags.add(old.owner());
                }
            }
            Map<Integer, List<Entry>> additionsByBag = new LinkedHashMap<>();
            for (Entry entry : entries.values()) {
                if (entry.count() > 0) additionsByBag.computeIfAbsent(entry.bag(), k -> new ArrayList<>()).add(entry);
            }
            for (int owner : order) {
                List<Entry> additions = additionsByBag.getOrDefault(owner, List.of());
                if (additions.isEmpty() && (!search.isEmpty() || shownBags.contains(owner))) continue;
                // A growing group gets an appended continuation while input is held, so later groups stay put.
                next.add(new Cell(null, bags.get(owner), owner, true));
                while (next.size() % columns != 0) next.add(new Cell(null, null, owner, true));
                for (Entry entry : additions) next.add(new Cell(entry, null, owner, false));
                if (additions.isEmpty()) next.add(new Cell(null, null, owner, false));
                while (next.size() % columns != 0) next.add(new Cell(null, null, owner, false));
            }
        }
        visibleCells = List.copyOf(next);
        cellsCache = new CellsCache(columns, state, held);
        return visibleCells;
    }

    private static List<Slot> bags(Snapshot snapshot) {
        if (!snapshot.valid()) return List.of();
        return snapshot.slots().stream().filter(s -> s.region() != Region.OTHER && s.bag())
                .sorted(Comparator.comparing(Slot::region).thenComparingInt(Slot::position)).toList();
    }
}
