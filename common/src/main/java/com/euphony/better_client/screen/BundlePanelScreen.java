package com.euphony.better_client.screen;

import com.euphony.better_client.client.events.BundlePanelEvent;
import com.euphony.better_client.config.Config;
import com.euphony.better_client.mixin.accessor.BundlePanelContainerScreenAccessor;
import com.euphony.better_client.mixin.accessor.BundlePanelRecipeBookAccessor;
import com.euphony.better_client.service.BundlePanelEffectsCache;
import com.euphony.better_client.service.BundlePanelInputTracker;
import com.euphony.better_client.service.BundlePanelSession;
import com.euphony.better_client.service.MinecraftBundlePanelMenu;
import com.euphony.better_client.utils.mc.KeyUtils;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

import static com.euphony.better_client.BetterClient.config;
import static com.euphony.better_client.service.BundlePanelSession.*;

/** Native inventory textures and virtual cells beside the survival inventory. */
public final class BundlePanelScreen {
    private static final int ROW_HEIGHT = 18;
    /** Side inset shared by the title, search field, grid, and scrollbar so their edges line up. */
    private static final int PADDING = 7;
    private static final int SCROLLBAR_GAP = 3;
    private static final int SCROLLBAR_WIDTH = 6;
    private static final int MIN_THUMB_HEIGHT = 18;
    private static final int CLOSE_SIZE = 11;
    private static final int HEADER_BUTTON_GAP = 2;
    private static final int CLOSE_Y = 5;
    private static final int SEARCH_Y = 18;
    private static final int SEARCH_HEIGHT = 12;
    private static final int GRID_TOP = 33;
    private static final int BOTTOM_PADDING = 7;
    /** How far a vanilla-aligned count and its drop shadow reach past the bottom of its cell. */
    private static final int COUNT_OVERHANG = 2;
    /** Delay before showing the working status bar so single-tick transfers never flicker it. */
    private static final long BUSY_DISPLAY_DELAY_NS = 200_000_000L;
    private static final int STATUS_MAX_LINES = 2;
    private static final Identifier INVENTORY = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");
    private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
    private static final Identifier BUTTON_HOVER = Identifier.withDefaultNamespace("widget/button_highlighted");
    private static final ItemStack BUNDLE_ICON = new ItemStack(Items.BUNDLE);
    private static final Component TITLE = text("title");
    private static final Component OPEN_HINT = text("open");
    private static final Component BACK_HINT = text("back");
    private static final Component COLLAPSE_HINT = text("collapse_hint");
    private static final Component SWITCH_TO_GROUPED = switchViewHint("view.grouped");
    private static final Component SWITCH_TO_MERGED = switchViewHint("view.merged");
    private static final Component EMPTY_LABEL = text("empty");
    private static final Component NO_RESULTS_LABEL = text("no_results");
    private static final Component WORKING_LABEL = text("working");
    private final Minecraft minecraft = Minecraft.getInstance();
    private final InventoryScreen screen;
    private final BundlePanelSession session;
    private final EditBox search;
    private final BundlePanelEffectsCache<Holder<MobEffect>, MobEffectInstance> effectsCache =
            new BundlePanelEffectsCache<>(new BundlePanelEffectsCache.EffectAdapter<>() {
                @Override
                public int amplifier(MobEffectInstance effect) {
                    return effect.getAmplifier();
                }

                @Override
                public int duration(MobEffectInstance effect) {
                    return effect.getDuration();
                }

                @Override
                public boolean isInfiniteDuration(MobEffectInstance effect) {
                    return effect.isInfiniteDuration();
                }

                @Override
                public int measureNameWidth(MobEffectInstance effect) {
                    Component name = effect.getEffect().value().getDisplayName();
                    if (effect.getAmplifier() >= 1 && effect.getAmplifier() <= 9) {
                        name = name.copy().append(" ").append(Component.translatable("enchantment.level." + (effect.getAmplifier() + 1)));
                    }
                    return minecraft.font.width(name);
                }

                @Override
                public int measureDurationWidth(MobEffectInstance effect, float tickrate) {
                    return minecraft.font.width(MobEffectUtil.formatDuration(effect, 1, tickrate));
                }
            });
    private List<Cell> rows = List.of();
    private Layout layout;
    private boolean hasUpdatedLayout;
    private boolean shiftedLeftPos;
    private int cachedLayoutScreenWidth = -1;
    private int cachedLayoutScreenHeight = -1;
    private int cachedLayoutLeft = Integer.MIN_VALUE;
    private int cachedLayoutTop = Integer.MIN_VALUE;
    private int cachedLayoutImageWidth = -1;
    private boolean cachedLayoutBookVisible;
    private int cachedLayoutEffectsWidth = -1;
    private boolean replacement;
    private boolean shieldRelease;
    private boolean draggingScrollbar;
    private double scrollbarGrabOffset;
    private int offset;
    private int columns;
    private double wheel;
    private State shown;
    private Outcome lastOutcome;
    private long failureUntil;
    private long busySince;

    public BundlePanelScreen(InventoryScreen screen) {
        this.screen = screen;
        session = new BundlePanelSession(new MinecraftBundlePanelMenu(screen), config.bundlePanelView, config.bundlePanelExpanded);
        search = new EditBox(minecraft.font, 0, 0, 129, 9, text("search"));
        search.setBordered(false);
        search.setTextColor(0xFFFFFFFF);
        search.setInvertHighlightedTextColor(false);
        search.setHint(text("search").copy().withColor(0xFFB8B8B8));
        search.setMaxLength(128);
        search.setResponder(value -> { session.search(value); rows = List.of(); offset = 0; });
        search.setVisible(false);
        shown = session.state();
    }

    public EditBox searchField() { return search; }
    public void tick() {
        BundlePanelEvent.reconcileHeldInput(minecraft.getWindow().handle(), minecraft.isWindowActive());
        session.inputHeld(anyInputHeld());
        session.tick();
    }
    public void close() {
        focusSearch(false);
        draggingScrollbar = false;
        busySince = 0;
        hasUpdatedLayout = false;
        shiftedLeftPos = false;
        effectsCache.reset();
        session.cancel();
    }

    private boolean anyInputHeld() {
        if (!minecraft.isWindowActive()) {
            BundlePanelEvent.clearHeldInput();
        }
        // An overlay can consume the release before it reaches the screen.
        if (draggingScrollbar && !BundlePanelInputTracker.CLIENT.isMouseHeld(InputConstants.MOUSE_BUTTON_LEFT)) {
            draggingScrollbar = false;
            shieldRelease = false;
        }
        return BundlePanelInputTracker.CLIENT.anyHeld();
    }

    private void focusSearch(boolean focused) {
        if (focused) screen.setFocused(search);
        else {
            if (screen.getFocused() == search) screen.setFocused(null);
            else if (search.isFocused()) search.setFocused(false);
            search.preeditUpdated(null);
        }
    }

    private BundlePanelContainerScreenAccessor geometry() { return (BundlePanelContainerScreenAccessor) screen; }
    private net.minecraft.client.gui.screens.recipebook.RecipeBookComponent<?> book() {
        return ((BundlePanelRecipeBookAccessor) screen).better_client$recipeBook();
    }

    private boolean available() { return session.busy() || !shown.bags().isEmpty(); }

    private int effectsWidth(int left) {
        if (minecraft.player == null || minecraft.level == null) return 0;
        return effectsCache.effectsWidth(
                minecraft.level,
                minecraft.player,
                minecraft.level.getGameTime(),
                minecraft.font,
                Language.getInstance(),
                minecraft.level.tickRateManager().tickrate(),
                minecraft.player.getActiveEffectsMap(),
                screen.width,
                left,
                geometry().better_client$imageWidth());
    }

    private boolean hasVisibleEffects(int left, int imageWidth) {
        if (minecraft.player == null || minecraft.level == null) return false;
        return BundlePanelEffectsCache.hasVisibleEffects(
                screen.width, left, imageWidth, minecraft.player.getActiveEffectsMap());
    }

    private void moveInventoryLeft(int oldLeft, int newLeft) {
        geometry().better_client$leftPos(newLeft);
        for (var child : screen.children()) {
            if (child instanceof ImageButton button && button.getX() == oldLeft + 104 && button.getY() == screen.height / 2 - 22) {
                button.setX(newLeft + 104);
            }
        }
    }

    private void updateLayout() {
        session.inputHeld(anyInputHeld());
        shown = session.state();
        if (!available()) {
            if (shiftedLeftPos) {
                int imageWidth = geometry().better_client$imageWidth();
                int base = book().updateScreenPosition(screen.width, imageWidth);
                int old = geometry().better_client$leftPos();
                if (old != base) {
                    moveInventoryLeft(old, base);
                }
                shiftedLeftPos = false;
            }
            if (replacement || draggingScrollbar || layout != null || search.isVisible() || search.isFocused()) {
                replacement = false;
                draggingScrollbar = false;
                layout = null;
                search.setVisible(false);
                focusSearch(false);
            }
            hasUpdatedLayout = true;
            return;
        }

        boolean bookVisible = book().isVisible();
        int imageWidth = geometry().better_client$imageWidth();
        int topPos = geometry().better_client$topPos();
        int base = book().updateScreenPosition(screen.width, imageWidth);
        int left;
        if (!shown.expanded() || bookVisible) {
            left = base;
        } else {
            boolean hasBaseEffects = hasVisibleEffects(base, imageWidth);
            left = session.inventoryLeft(screen.width, base, imageWidth, false, hasBaseEffects, true);
        }
        int old = geometry().better_client$leftPos();
        if (old != left) {
            moveInventoryLeft(old, left);
        }
        shiftedLeftPos = left != base;

        int leftEffects = (!shown.expanded() || session.fitsLeft(screen.width, left, bookVisible))
                ? 0
                : effectsWidth(left);
        if (layout == null
                || cachedLayoutScreenWidth != screen.width
                || cachedLayoutScreenHeight != screen.height
                || cachedLayoutLeft != left
                || cachedLayoutTop != topPos
                || cachedLayoutImageWidth != imageWidth
                || cachedLayoutBookVisible != bookVisible
                || cachedLayoutEffectsWidth != leftEffects) {
            layout = session.layout(screen.width, screen.height, left, topPos, imageWidth, bookVisible, leftEffects);
            cachedLayoutScreenWidth = screen.width;
            cachedLayoutScreenHeight = screen.height;
            cachedLayoutLeft = left;
            cachedLayoutTop = topPos;
            cachedLayoutImageWidth = imageWidth;
            cachedLayoutBookVisible = bookVisible;
            cachedLayoutEffectsWidth = leftEffects;
            int availableForGrid = Math.max(ROW_HEIGHT, layout.width() - PADDING * 2 - SCROLLBAR_GAP - SCROLLBAR_WIDTH);
            int nextColumns = Math.max(1, availableForGrid / ROW_HEIGHT);
            if (columns != nextColumns) { columns = nextColumns; rows = List.of(); offset = 0; }
            Layout searchBox = searchRect();
            search.setX(searchBox.x() + 3);
            search.setY(searchBox.y() + 2);
            search.setWidth(Math.max(1, searchBox.width() - 6));
        }
        if (!shown.expanded() || layout.placement() != Placement.SWITCH || bookVisible) replacement = false;
        boolean searchVisible = shown.expanded() && (layout.placement() != Placement.SWITCH || replacement);
        if (search.isVisible() != searchVisible) {
            search.setVisible(searchVisible);
        }
        if (!searchVisible) {
            if (search.isFocused() || screen.getFocused() == search) focusSearch(false);
            draggingScrollbar = false;
        }
        hasUpdatedLayout = true;
    }

    public boolean replacesInventory() {
        updateLayout();
        return available() && shown.expanded() && replacement;
    }

    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        render(graphics, mouseX, mouseY, delta, true);
    }

    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, boolean refreshLayout) {
        if (refreshLayout || !hasUpdatedLayout || (available() && layout == null)) {
            updateLayout();
        }
        if (!available()) return;
        graphics.nextStratum();
        if (!shown.expanded() || layout.placement() == Placement.SWITCH && !replacement) {
            Layout toggle = toggleButton();
            button(graphics, toggle, mouseX, mouseY);
            graphics.item(BUNDLE_ICON, toggle.x() + 1, toggle.y() + 1);
            if (toggle.contains(mouseX, mouseY)) graphics.setTooltipForNextFrame(OPEN_HINT, mouseX, mouseY);
            return;
        }
        inventoryFrame(graphics);
        Layout viewBtn = viewButton();
        int titleX = contentX();
        int maxTitleWidth = Math.max(1, viewBtn.x() - titleX - 3);
        if (minecraft.font.width(TITLE) <= maxTitleWidth) {
            graphics.text(minecraft.font, TITLE, titleX, layout.y() + 6, 0xFF404040, false);
        } else {
            graphics.text(minecraft.font, Language.getInstance().getVisualOrder(minecraft.font.substrByWidth(TITLE, maxTitleWidth)),
                    titleX, layout.y() + 6, 0xFF404040, false);
        }
        boolean viewHovered = viewBtn.contains(mouseX, mouseY);
        renderViewButton(graphics, viewBtn, shown.view(), viewHovered);
        if (viewHovered) {
            graphics.setTooltipForNextFrame(shown.view() == View.MERGED ? SWITCH_TO_GROUPED : SWITCH_TO_MERGED, mouseX, mouseY);
        }
        Layout close = collapseButton();
        boolean closeHovered = close.contains(mouseX, mouseY);
        renderCloseButton(graphics, close, closeHovered);
        if (closeHovered) graphics.setTooltipForNextFrame(replacement ? BACK_HINT : COLLAPSE_HINT, mouseX, mouseY);
        renderSearchBox(graphics, searchRect(), mouseX, mouseY, delta);
        Layout grid = grid();
        rows = session.cells(columns, shown);
        int visibleRows = visibleRows(grid);
        int rowCount = rowCount();
        offset = Math.clamp(offset, 0, Math.max(0, rowCount - visibleRows));
        // A count matches vanilla's baseline, so its shadow can hang COUNT_OVERHANG below the cell.
        // Extend the scissor to keep the last visible row from clipping it.
        graphics.enableScissor(grid.x(), grid.y(), grid.x() + grid.width(), grid.y() + grid.height() + COUNT_OVERHANG);
        for (int r = 0; r < visibleRows; r++) for (int c = 0; c < columns; c++) {
            int index = (offset + r) * columns + c;
            Cell row = index < rows.size() ? rows.get(index) : null;
            int x = grid.x() + c * ROW_HEIGHT, y = grid.y() + r * ROW_HEIGHT;
            if (row != null && row.header()) {
                if (row.bag() != null) renderBag(graphics, row.bag(), grid.x(), y, grid.width(), mouseX, mouseY);
                continue;
            }
            slotBackground(graphics, x, y);
            boolean hovered = containsRect(x, y, ROW_HEIGHT, ROW_HEIGHT, mouseX, mouseY);
            Entry entry = row == null ? null : row.entry();
            ItemStack rendered = entry != null && entry.count() > 0 ? renderItem(graphics, entry, x, y) : null;
            if (hovered) {
                graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x80FFFFFF);
                if (rendered != null) itemTooltip(graphics, rendered, mouseX, mouseY);
            }
        }
        graphics.disableScissor();
        renderScrollbar(graphics, scrollbarTrack(grid), rowCount, visibleRows, mouseX, mouseY);
        if (shown.entries().isEmpty()) {
            renderEmptyBadge(graphics, grid, search.getValue().isEmpty() ? EMPTY_LABEL : NO_RESULTS_LABEL);
        }
        long now = System.nanoTime();
        if (session.busy()) {
            if (busySince == 0) busySince = now;
        } else {
            busySince = 0;
        }
        Outcome outcome = session.outcome();
        if (outcome != lastOutcome) {
            lastOutcome = outcome;
            failureUntil = outcome.failure() == Failure.NONE ? 0 : now + 4_000_000_000L;
        }
        if (busySince != 0 && now - busySince >= BUSY_DISPLAY_DELAY_NS) {
            renderStatusBar(graphics, grid, WORKING_LABEL, false, mouseX, mouseY);
        } else if (now < failureUntil) {
            renderStatusBar(graphics, grid, failure(outcome.failure()), true, mouseX, mouseY);
        }
    }

    private ItemStack renderItem(GuiGraphicsExtractor graphics, Entry entry, int x, int y) {
        ItemStack item = MinecraftBundlePanelMenu.displayStack(entry.item());
        graphics.item(item, x + 1, y + 1);
        graphics.itemDecorations(minecraft.font, item, x + 1, y + 1, "");
        renderCount(graphics, entry.count(), x, y);
        return item;
    }

    private void renderCount(GuiGraphicsExtractor graphics, int count, int x, int y) {
        String label = Integer.toString(count);
        Font font = minecraft.font;
        int width = font.width(label);
        // Pin the bottom-right corner to the box vanilla itemCount produces, which draws at
        // (iconX + 19 - 2 - width, iconY + 6 + 3) with the cell's icon origin at (x + 1, y + 1).
        // At full scale that is the right edge x + 18 and the bottom edge y + 19, so one- and
        // two-digit counts stay pixel-identical to the survival inventory. Longer totals shrink
        // away from that same corner instead of drifting to the top.
        float scale = Math.min(1.0F, (float) (ROW_HEIGHT - 4) / (width + 1));
        float right = x + 1 + 17;
        float bottom = y + 1 + 6 + 3 + font.lineHeight;
        graphics.pose().pushMatrix();
        graphics.pose().translate(right - (float) width * scale, bottom - font.lineHeight * scale);
        graphics.pose().scale(scale, scale);
        graphics.text(font, label, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popMatrix();
    }

    private void renderBag(GuiGraphicsExtractor graphics, Slot bag, int x, int y, int gridWidth, int mx, int my) {
        ItemStack item = MinecraftBundlePanelMenu.displayStack(bag.stack().item());
        graphics.item(item, x + 1, y + 1);
        graphics.itemDecorations(minecraft.font, item, x + 1, y + 1);
        float fullness = BundleItem.getFullnessDisplay(item);
        String capacity = Math.round(fullness * 100) + "%";
        int capacityX = x + gridWidth - minecraft.font.width(capacity) - 2;
        int capacityColor = fullness >= 1 ? 0xFFAA2020 : fullness >= 0.75f ? 0xFF985000 : 0xFF606060;
        graphics.text(minecraft.font, Language.getInstance().getVisualOrder(minecraft.font.substrByWidth(
                item.getHoverName(), Math.max(1, capacityX - x - ROW_HEIGHT - 5))), x + ROW_HEIGHT + 2, y + 5, 0xFF303030, false);
        graphics.text(minecraft.font, capacity, capacityX, y + 5, capacityColor, false);
        if (containsRect(x, y, gridWidth, ROW_HEIGHT, mx, my))
            itemTooltip(graphics, item, mx, my);
    }

    private static boolean containsRect(int x, int y, int width, int height, int mx, int my) {
        return mx >= x && my >= y && mx < x + width && my < y + height;
    }

    private void itemTooltip(GuiGraphicsExtractor graphics, ItemStack item, int x, int y) {
        graphics.setTooltipForNextFrame(minecraft.font, Screen.getTooltipFromItem(minecraft, item),
                item.getTooltipImage(), x, y, item.get(DataComponents.TOOLTIP_STYLE));
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        updateLayout();
        if (!available()) return false;
        State state = shown;
        if (!state.expanded() || layout.placement() == Placement.SWITCH && !replacement) {
            if (!toggleButton().contains(event.x(), event.y())) return false;
            shieldRelease = true;
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                session.expanded(true);
                config.bundlePanelExpanded = true;
                Config.save();
                if (book().isVisible()) { book().toggleVisibility(); screen.resize(screen.width, screen.height); }
                updateLayout();
                replacement = layout.placement() == Placement.SWITCH;
            }
            return true;
        }
        if (!replacement && !layout.contains(event.x(), event.y())) {
            session.cancel(); focusSearch(false); return false;
        }
        if (replacement && !layout.contains(event.x(), event.y())) return true;
        shieldRelease = true;
        if (collapseButton().contains(event.x(), event.y()) && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            session.cancel();
            replacement = false;
            draggingScrollbar = false;
            session.expanded(false); config.bundlePanelExpanded = false; Config.save();
            focusSearch(false);
        } else if (viewButton().contains(event.x(), event.y()) && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            View next = session.toggleView();
            config.bundlePanelView = next;
            Config.save();
            rows = List.of();
            offset = 0;
            draggingScrollbar = false;
            focusSearch(false);
        } else if (searchRect().contains(event.x(), event.y())) {
            focusSearch(true);
            if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                if (!search.getValue().isEmpty()) search.setValue("");
            } else {
                search.mouseClicked(event, doubleClick);
            }
        } else if (scrollbarTrack(grid()).contains(event.x(), event.y()) && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            focusSearch(false);
            beginScrollbarDrag(event.y());
        } else {
            focusSearch(false);
            Gesture gesture = event.button() == InputConstants.MOUSE_BUTTON_LEFT ? Gesture.LEFT
                    : event.button() == InputConstants.MOUSE_BUTTON_RIGHT ? Gesture.RIGHT : null;
            if (gesture != null) {
                Cell row = rowAt(event.x(), event.y());
                if (row != null && !row.header() && (state.view() == View.MERGED
                        || state.bags().stream().anyMatch(b -> b.id() == row.owner())))
                    session.interact(row.entry() == null || row.entry().count() == 0 ? null : row.entry().id(),
                        row.owner(), gesture, event.hasControlDown(), event.hasShiftDown());
                else if (row == null && state.view() == View.MERGED && grid().contains(event.x(), event.y()))
                    session.interact(null, -1, gesture, event.hasControlDown(), event.hasShiftDown());
            }
        }
        return true;
    }

    public boolean mouseReleased(MouseButtonEvent event) {
        boolean handled = draggingScrollbar || shieldRelease || replacement || available() && layout != null
                && layout.placement() != Placement.SWITCH && layout.contains(event.x(), event.y()) && shown.expanded();
        draggingScrollbar = false;
        shieldRelease = false;
        return handled;
    }

    public boolean mouseDragged(MouseButtonEvent event) {
        if (draggingScrollbar) {
            updateScrollbarDrag(event.y());
            return true;
        }
        return shieldRelease || replacement;
    }

    public boolean mouseScrolled(double x, double y, double amount) {
        updateLayout();
        if (!available()) return false;
        if (!shown.expanded() || layout.placement() == Placement.SWITCH && !replacement) return toggleButton().contains(x, y);
        if (!replacement && !layout.contains(x, y)) return false;
        Layout grid = grid();
        if (!grid.contains(x, y) && !scrollbarTrack(grid).contains(x, y)) return true;
        if (!KeyUtils.hasShiftDown() || !grid.contains(x, y)) { offset -= (int) Math.signum(amount); wheel = 0; return true; }
        if (wheel * amount < 0) wheel = 0;
        wheel += amount;
        Cell row = rowAt(x, y);
        while (Math.abs(wheel) >= 1) {
            int direction = wheel > 0 ? 1 : -1;
            wheel -= direction;
            if (row != null && row.entry() != null && row.entry().count() > 0) session.interact(row.entry().id(), row.owner(),
                    direction > 0 ? Gesture.WHEEL_UP : Gesture.WHEEL_DOWN, KeyUtils.hasControlDown(), true);
        }
        return true;
    }

    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            if (search.isFocused()) { focusSearch(false); return true; }
            if (replacement) { session.cancel(); replacement = false; return true; }
            session.cancel(); return false;
        }
        if (search.isFocused() && event.key() == InputConstants.KEY_TAB) return false;
        if (search.isFocused()) { search.keyPressed(event); return true; }
        return replacement;
    }
    public boolean charTyped(CharacterEvent event) { return search.isFocused() && search.charTyped(event) || replacement; }
    public boolean capturesInput() { return search.isFocused() || replacement; }

    private Cell rowAt(double x, double y) {
        Layout grid = grid();
        if (!grid.contains(x, y)) return null;
        int r = offset + (int) (y - grid.y()) / ROW_HEIGHT;
        int index = r * columns + (int) (x - grid.x()) / ROW_HEIGHT;
        if (index >= rows.size()) return null;
        Cell row = rows.get(index);
        return row.header() ? rows.get(r * columns) : row;
    }

    private int contentWidth() { return columns * ROW_HEIGHT + SCROLLBAR_GAP + SCROLLBAR_WIDTH; }
    private int contentX() { return layout.x() + Math.max(PADDING, (layout.width() - contentWidth()) / 2); }
    private Layout searchRect() {
        return new Layout(layout.placement(), contentX(), layout.y() + SEARCH_Y, contentWidth(), SEARCH_HEIGHT);
    }
    private Layout grid() {
        int height = Math.max(ROW_HEIGHT, (layout.height() - GRID_TOP - BOTTOM_PADDING) / ROW_HEIGHT * ROW_HEIGHT);
        return new Layout(layout.placement(), contentX(), layout.y() + GRID_TOP, columns * ROW_HEIGHT, height);
    }
    private Layout scrollbarTrack(Layout grid) {
        return new Layout(layout.placement(), grid.x() + grid.width() + SCROLLBAR_GAP, grid.y(), SCROLLBAR_WIDTH, grid.height());
    }
    private int visibleRows(Layout grid) { return Math.max(1, grid.height() / ROW_HEIGHT); }
    private int rowCount() { return (rows.size() + columns - 1) / columns; }

    private record ScrollbarMetrics(int innerX, int innerY, int innerW, int innerH, int maxOffset, int thumbH, int travel, int thumbY) {}

    private ScrollbarMetrics scrollbarMetrics(Layout track, int rowCount, int visibleRows) {
        int innerX = track.x() + 1;
        int innerY = track.y() + 1;
        int innerW = Math.max(1, track.width() - 2);
        int innerH = Math.max(1, track.height() - 2);
        int maxOffset = Math.max(0, rowCount - visibleRows);
        int thumbH = thumbHeight(innerH, rowCount, visibleRows);
        int travel = Math.max(1, innerH - thumbH);
        int thumbY = maxOffset == 0 ? innerY : innerY + Math.round((float) offset * travel / maxOffset);
        return new ScrollbarMetrics(innerX, innerY, innerW, innerH, maxOffset, thumbH, travel, thumbY);
    }

    private void beginScrollbarDrag(double mouseY) {
        Layout grid = grid();
        ScrollbarMetrics m = scrollbarMetrics(scrollbarTrack(grid), rowCount(), visibleRows(grid));
        if (m.maxOffset() <= 0) return;
        draggingScrollbar = true;
        if (mouseY >= m.thumbY() && mouseY < m.thumbY() + m.thumbH()) {
            scrollbarGrabOffset = mouseY - m.thumbY();
        } else {
            scrollbarGrabOffset = m.thumbH() / 2.0;
            updateScrollbarDrag(mouseY);
        }
    }

    private void updateScrollbarDrag(double mouseY) {
        Layout grid = grid();
        ScrollbarMetrics m = scrollbarMetrics(scrollbarTrack(grid), rowCount(), visibleRows(grid));
        if (m.maxOffset() <= 0) { offset = 0; return; }
        double clamped = Math.clamp(mouseY - scrollbarGrabOffset - m.innerY(), 0.0, m.travel());
        offset = Math.clamp((int) Math.round(clamped * m.maxOffset() / m.travel()), 0, m.maxOffset());
    }

    private static int thumbHeight(int trackHeight, int rowCount, int visibleRows) {
        if (rowCount <= visibleRows) return Math.min(MIN_THUMB_HEIGHT, trackHeight);
        return Math.clamp(Math.round((float) trackHeight * visibleRows / rowCount), Math.min(MIN_THUMB_HEIGHT, trackHeight), trackHeight);
    }

    private Layout toggleButton() {
        Placement placement = layout == null ? Placement.SWITCH : layout.placement();
        return new Layout(placement, geometry().better_client$leftPos() + geometry().better_client$imageWidth() - 23,
                geometry().better_client$topPos() + 5, 18, 18);
    }
    private Layout collapseButton() { return new Layout(layout.placement(), contentX() + contentWidth() - CLOSE_SIZE, layout.y() + CLOSE_Y, CLOSE_SIZE, CLOSE_SIZE); }
    private Layout viewButton() { return new Layout(layout.placement(), contentX() + contentWidth() - CLOSE_SIZE * 2 - HEADER_BUTTON_GAP, layout.y() + CLOSE_Y, CLOSE_SIZE, CLOSE_SIZE); }

    private void button(GuiGraphicsExtractor graphics, Layout rect, int mx, int my) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, rect.contains(mx, my) ? BUTTON_HOVER : BUTTON,
                rect.x(), rect.y(), rect.width(), rect.height());
    }

    private int renderHeaderButtonFrame(GuiGraphicsExtractor graphics, Layout rect, boolean hovered) {
        drawBevelBox(graphics, rect.x(), rect.y(), rect.width(), rect.height(),
                hovered ? 0xFFD8D8D8 : 0xFFC6C6C6,
                hovered ? 0xFFFFFFFF : 0xFFE2E2E2,
                hovered ? 0xFF555555 : 0xFF8B8B8B);
        return hovered ? 0xFF202020 : 0xFF4F4F4F;
    }

    private void renderViewButton(GuiGraphicsExtractor graphics, Layout rect, View view, boolean hovered) {
        int x = rect.x(), y = rect.y();
        int glyph = renderHeaderButtonFrame(graphics, rect, hovered);
        if (view == View.MERGED) {
            graphics.fill(x + 3, y + 3, x + 5, y + 5, glyph);
            graphics.fill(x + 6, y + 3, x + 8, y + 5, glyph);
            graphics.fill(x + 3, y + 6, x + 5, y + 8, glyph);
            graphics.fill(x + 6, y + 6, x + 8, y + 8, glyph);
        } else {
            for (int row = 0; row < 3; row++) {
                int ry = y + 3 + row * 2;
                graphics.fill(x + 3, ry, x + 4, ry + 1, glyph);
                graphics.fill(x + 5, ry, x + 8, ry + 1, glyph);
            }
        }
    }

    private void renderCloseButton(GuiGraphicsExtractor graphics, Layout rect, boolean hovered) {
        int x = rect.x(), y = rect.y();
        int cross = renderHeaderButtonFrame(graphics, rect, hovered);
        for (int i = 0; i < 5; i++) {
            graphics.fill(x + 3 + i, y + 3 + i, x + 4 + i, y + 4 + i, cross);
            graphics.fill(x + 7 - i, y + 3 + i, x + 8 - i, y + 4 + i, cross);
        }
    }

    private void renderSearchBox(GuiGraphicsExtractor graphics, Layout rect, int mouseX, int mouseY, float delta) {
        drawSunkenBox(graphics, rect, search.isFocused() ? 0xFF3E3E3E : 0xFF525252);
        search.extractWidgetRenderState(graphics, mouseX, mouseY, delta);
    }

    private void renderScrollbar(GuiGraphicsExtractor graphics, Layout track, int rowCount, int visibleRows, int mouseX, int mouseY) {
        drawSunkenBox(graphics, track, 0xFF8B8B8B);
        ScrollbarMetrics m = scrollbarMetrics(track, rowCount, visibleRows);
        boolean active = m.maxOffset() > 0;
        boolean hovered = active && (draggingScrollbar
                || mouseX >= m.innerX() && mouseX < m.innerX() + m.innerW()
                && mouseY >= m.thumbY() && mouseY < m.thumbY() + m.thumbH());
        drawBevelBox(graphics, m.innerX(), m.thumbY(), m.innerW(), m.thumbH(),
                !active ? 0xFF7B7B7B : hovered ? 0xFFDCDCDC : 0xFFC6C6C6,
                !active ? 0xFF888888 : 0xFFFFFFFF,
                !active ? 0xFF666666 : 0xFF555555);
    }

    private void drawSunkenBox(GuiGraphicsExtractor graphics, Layout rect, int interiorColor) {
        drawBevelBox(graphics, rect.x(), rect.y(), rect.width(), rect.height(), 0xFF8B8B8B, 0xFF373737, 0xFFFFFFFF);
        graphics.fill(rect.x() + 1, rect.y() + 1, rect.x() + rect.width() - 1, rect.y() + rect.height() - 1, interiorColor);
    }

    private void drawBevelBox(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int fill, int topLeft, int bottomRight) {
        graphics.fill(x, y, x + w, y + h, fill);
        graphics.fill(x, y, x + w - 1, y + 1, topLeft);
        graphics.fill(x, y, x + 1, y + h - 1, topLeft);
        graphics.fill(x + 1, y + h - 1, x + w, y + h, bottomRight);
        graphics.fill(x + w - 1, y + 1, x + w, y + h, bottomRight);
    }

    private void renderEmptyBadge(GuiGraphicsExtractor graphics, Layout grid, Component label) {
        String clipped = clipWithEllipsis(label.getString(), grid.width() - 16, false);
        int textW = minecraft.font.width(clipped);
        int pillW = textW + 10;
        int pillH = minecraft.font.lineHeight + 6;
        int px = grid.x() + (grid.width() - pillW) / 2;
        int py = grid.y() + (grid.height() - pillH) / 2;
        graphics.fill(px, py, px + pillW, py + pillH, 0xB8242424);
        graphics.fill(px, py, px + pillW, py + 1, 0x60FFFFFF);
        graphics.fill(px, py + pillH - 1, px + pillW, py + pillH, 0x80000000);
        graphics.text(minecraft.font, clipped, px + 5, py + 3, 0xFFEAEAEA, true);
    }

    private void renderStatusBar(GuiGraphicsExtractor graphics, Layout grid, Component message, boolean error, int mouseX, int mouseY) {
        int maxTextWidth = Math.max(1, grid.width() - 6);
        List<FormattedText> wrapped = minecraft.font.splitIgnoringLanguage(message, maxTextWidth);
        if (wrapped.isEmpty()) return;
        boolean truncated = wrapped.size() > STATUS_MAX_LINES;
        int lineCount = Math.min(STATUS_MAX_LINES, wrapped.size());
        int lineStep = minecraft.font.lineHeight + 1;
        int barH = lineCount * minecraft.font.lineHeight + (lineCount - 1) + 4;
        int barY = grid.y() + grid.height() - barH;
        int bg = error ? 0xD83A1212 : 0xCC222222;
        int accent = error ? 0xFFE05A5A : 0xFF9A9A9A;
        int fg = error ? 0xFFFFD8D8 : 0xFFFFFFFF;
        graphics.fill(grid.x(), barY, grid.x() + grid.width(), grid.y() + grid.height(), bg);
        graphics.fill(grid.x(), barY, grid.x() + grid.width(), barY + 1, accent);
        for (int i = 0; i < lineCount; i++) {
            int y = barY + 2 + i * lineStep;
            if (truncated && i == lineCount - 1) {
                graphics.text(minecraft.font, clipWithEllipsis(wrapped.get(i).getString().stripTrailing(), maxTextWidth, true),
                        grid.x() + 3, y, fg, true);
            } else {
                graphics.text(minecraft.font, Language.getInstance().getVisualOrder(wrapped.get(i)), grid.x() + 3, y, fg, true);
            }
        }
        if (truncated && mouseX >= grid.x() && mouseX < grid.x() + grid.width()
                && mouseY >= barY && mouseY < grid.y() + grid.height()) {
            graphics.setTooltipForNextFrame(message, mouseX, mouseY);
        }
    }
    private void slotBackground(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY, x, y, 7, 83, ROW_HEIGHT, ROW_HEIGHT, 256, 256);
    }
    private void inventoryFrame(GuiGraphicsExtractor graphics) {
        int x = layout.x(), y = layout.y(), w = layout.width(), h = layout.height();
        graphics.fill(x + 4, y + 4, x + w - 4, y + h - 4, 0xFFC6C6C6);
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY, x, y, 0, 0, 4, 4, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY, x + w - 4, y, 172, 0, 4, 4, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY, x, y + h - 4, 0, 162, 4, 4, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY, x + w - 4, y + h - 4, 172, 162, 4, 4, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY, x + 4, y, 4, 0, w - 8, 4, 1, 4, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY, x + 4, y + h - 4, 4, 162, w - 8, 4, 1, 4, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY, x, y + 4, 0, 4, 4, h - 8, 4, 1, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY, x + w - 4, y + 4, 172, 4, 4, h - 8, 4, 1, 256, 256);
    }

    private String clipWithEllipsis(String value, int width, boolean forceEllipsis) {
        int limit = Math.max(1, width);
        if (!forceEllipsis && minecraft.font.width(value) <= limit) return value;
        String ellipsis = "…";
        int ellipsisWidth = minecraft.font.width(ellipsis);
        if (limit <= ellipsisWidth) return minecraft.font.plainSubstrByWidth(ellipsis, limit);
        return minecraft.font.plainSubstrByWidth(value, limit - ellipsisWidth).stripTrailing() + ellipsis;
    }
    private static Component switchViewHint(String target) {
        return Component.translatable("info.better_client.bundle_panel.switch_view", text(target));
    }
    private static Component text(String key, Object... args) { return Component.translatable("text.better_client.bundle_panel." + key, args); }
    private static Component failure(Failure failure) { return text("failure." + failure.name().toLowerCase(Locale.ROOT)); }
}
