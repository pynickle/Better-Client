package com.euphony.better_client.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.euphony.better_client.service.BundlePanelSession.Region;
import static com.euphony.better_client.service.BundlePanelSession.Slot;
import static com.euphony.better_client.service.BundlePanelSession.Snapshot;
import static com.euphony.better_client.service.BundlePanelSession.Stack;

/**
 * Snapshot cache for bundle panel menu adapters with an O(1) identity + component-token fast path
 * that skips bundle-contents lookups and deep component equality on unchanged container slots.
 */
public final class BundlePanelSlotCache<S, C> {
    public interface StackAdapter<S, C> {
        boolean isEmpty(S stack);

        int count(S stack);

        /**
         * Captures a token identifying the stack's current component state and arms copy-on-write
         * tracking if supported. Returning {@code null} disables the fast path for this stack.
         */
        Object captureComponentToken(S stack);

        /**
         * Returns {@code true} only when the stack's components are guaranteed unchanged since
         * {@code token} was captured for this same stack instance.
         */
        boolean matchesComponentToken(S stack, Object token);

        C bundleContents(S stack);

        int selectedIndex(C contents);

        boolean isSameItemSameComponents(S a, S b);

        Stack describe(S stack);

        S sampleStack(Stack described);

        List<Stack> describeContents(C contents);
    }

    public interface MenuSource<S> {
        boolean valid();

        int containerId();

        int slotCount();

        int slotId(int index);

        Region slotRegion(int index);

        int slotPosition(int index);

        int slotLimit(int index);

        S slotItem(int index);

        S carriedItem();
    }

    private final StackAdapter<S, C> adapter;
    private SlotEntry<S, C>[] slotEntries;
    private final StackEntry<S, C> cursorEntry = new StackEntry<>();
    private Stack cachedCursorStack = Stack.EMPTY;
    private Snapshot cachedSnapshot;
    private boolean cachedValid;
    private int cachedContainerId = -1;

    @SuppressWarnings("unchecked")
    public BundlePanelSlotCache(StackAdapter<S, C> adapter) {
        this.adapter = Objects.requireNonNull(adapter, "adapter");
        this.slotEntries = new SlotEntry[0];
    }

    @SuppressWarnings("unchecked")
    public Snapshot read(MenuSource<S> source) {
        boolean valid = source.valid();
        int containerId = source.containerId();
        int size = source.slotCount();
        boolean changed = cachedSnapshot == null
                || cachedValid != valid
                || cachedContainerId != containerId
                || slotEntries.length != size;

        if (slotEntries.length != size) {
            slotEntries = new SlotEntry[size];
            for (int i = 0; i < size; i++) {
                slotEntries[i] = new SlotEntry<>();
            }
        }

        for (int i = 0; i < size; i++) {
            int id = source.slotId(i);
            Region region = source.slotRegion(i);
            int position = source.slotPosition(i);
            int limit = source.slotLimit(i);
            S item = source.slotItem(i);
            SlotEntry<S, C> entry = slotEntries[i];
            boolean metaMatches = entry.metaMatches(id, region, position, limit);
            if (!metaMatches || !entry.stack.matches(adapter, item)) {
                boolean empty = adapter.isEmpty(item);
                C contents;
                int selected;
                if (empty) {
                    contents = null;
                    selected = -1;
                } else if (metaMatches && entry.stack.contentsFetched) {
                    contents = entry.stack.fetchedContents;
                    selected = entry.stack.fetchedSelected;
                } else {
                    contents = adapter.bundleContents(item);
                    selected = contents == null ? -1 : adapter.selectedIndex(contents);
                }
                List<Stack> contentsList = contents == null ? List.of() : adapter.describeContents(contents);
                Stack described = empty ? Stack.EMPTY : adapter.describe(item);
                Slot built = new Slot(id, region, position, described, contentsList, limit, selected);
                entry.update(adapter, id, region, position, limit, item, contents, selected, built);
                changed = true;
            }
        }

        S carried = source.carriedItem();
        if (!cursorEntry.matches(adapter, carried)) {
            boolean empty = adapter.isEmpty(carried);
            C cursorContents;
            int cursorSelected;
            if (empty) {
                cursorContents = null;
                cursorSelected = -1;
            } else if (cursorEntry.contentsFetched) {
                cursorContents = cursorEntry.fetchedContents;
                cursorSelected = cursorEntry.fetchedSelected;
            } else {
                cursorContents = adapter.bundleContents(carried);
                cursorSelected = cursorContents == null ? -1 : adapter.selectedIndex(cursorContents);
            }
            cachedCursorStack = empty ? Stack.EMPTY : adapter.describe(carried);
            cursorEntry.update(adapter, carried, cursorContents, cursorSelected, cachedCursorStack);
            changed = true;
        }

        if (!changed) {
            return cachedSnapshot;
        }

        List<Slot> slots = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            slots.add(slotEntries[i].slot);
        }
        cachedValid = valid;
        cachedContainerId = containerId;
        // State IDs acknowledge predictions, so they must not invalidate an otherwise equal snapshot.
        cachedSnapshot = new Snapshot(containerId, 0, valid, cachedCursorStack, slots);
        return cachedSnapshot;
    }

    private static final class StackEntry<S, C> {
        private S source;
        private Object componentToken;
        private S sample;
        private int count;
        private C contents;
        private int selected = -1;

        boolean contentsFetched;
        C fetchedContents;
        int fetchedSelected = -1;

        boolean matches(StackAdapter<S, C> adapter, S item) {
            contentsFetched = false;
            fetchedContents = null;
            fetchedSelected = -1;
            if (adapter.isEmpty(item)) {
                return count == 0;
            }
            int itemCount = adapter.count(item);
            if (count != itemCount) {
                return false;
            }
            if (item == source && componentToken != null && adapter.matchesComponentToken(item, componentToken)) {
                return true;
            }
            C currentContents = adapter.bundleContents(item);
            int currentSelected = currentContents == null ? -1 : adapter.selectedIndex(currentContents);
            if (this.selected != currentSelected || !Objects.equals(this.contents, currentContents)
                    || sample == null || !adapter.isSameItemSameComponents(item, sample)) {
                contentsFetched = true;
                fetchedContents = currentContents;
                fetchedSelected = currentSelected;
                return false;
            }
            // Equal replacement stack or reverted in-place edit: re-arm the fast path without rebuilding.
            this.source = item;
            this.contents = currentContents;
            this.componentToken = adapter.captureComponentToken(item);
            return true;
        }

        void update(StackAdapter<S, C> adapter, S item, C contents, int selected, Stack described) {
            contentsFetched = false;
            fetchedContents = null;
            fetchedSelected = -1;
            if (described.empty() || adapter.isEmpty(item)) {
                this.source = null;
                this.componentToken = null;
                this.sample = null;
                this.count = 0;
                this.contents = null;
                this.selected = -1;
            } else {
                this.source = item;
                this.sample = adapter.sampleStack(described);
                this.count = adapter.count(item);
                this.contents = contents;
                this.selected = selected;
                this.componentToken = adapter.captureComponentToken(item);
            }
        }
    }

    private static final class SlotEntry<S, C> {
        final StackEntry<S, C> stack = new StackEntry<>();
        private int id;
        private Region region;
        private int position;
        private int limit;
        Slot slot;

        boolean metaMatches(int id, Region region, int position, int limit) {
            return slot != null
                    && this.id == id
                    && this.region == region
                    && this.position == position
                    && this.limit == limit;
        }

        void update(
                StackAdapter<S, C> adapter,
                int id,
                Region region,
                int position,
                int limit,
                S item,
                C contents,
                int selected,
                Slot slot) {
            this.id = id;
            this.region = region;
            this.position = position;
            this.limit = limit;
            this.stack.update(adapter, item, contents, selected, slot.stack());
            this.slot = slot;
        }
    }
}
