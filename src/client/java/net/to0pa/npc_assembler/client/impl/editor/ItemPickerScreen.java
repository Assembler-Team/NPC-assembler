package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import net.to0pa.npc_assembler.impl.block.ItemData;
import net.to0pa.npc_assembler.impl.theme.Theme;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;
import java.util.function.Supplier;

// Picks an item like the creative inventory, plus a tab with the player's inventory.
@ApiStatus.Internal
public final class ItemPickerScreen extends PickerScreen<ItemStack> {
    private static final int SLOT = 18;
    private static final int COLS = 13;
    private static final int PAD = 8;
    private static final int TAB = 18;
    private static final int TAB_GAP = 2;
    private static final int SCROLL_W = 6;

    static boolean lastPickFromInventory;
    private static int lastTab;

    private record Tab(Component name, ItemStack icon, Supplier<List<ItemStack>> items, boolean inventory) {
    }

    private final List<Tab> tabs = new ArrayList<>();
    private int tab;
    private List<ItemStack> shown = List.of();
    private int scrollRow;
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int tabsY;
    private int tabsPerRow;
    private int gridX;
    private int gridY;
    private int rows;
    private EditBox search;

    // the block of the last pick in block mode (null when the pick was not a block)
    static @Nullable Block lastPickedBlock;

    // block mode (the Block value block): only blocks are listed, plus a tab of the blocks that have no item
    private final boolean blocks;
    private final Predicate<ItemStack> filter;
    private final Map<ItemStack, Block> itemless = new IdentityHashMap<>();

    public ItemPickerScreen(EditorScreen parent, Consumer<ItemStack> onPick) {
        this(parent, false, onPick);
    }

    public ItemPickerScreen(EditorScreen parent, boolean blocks, Consumer<ItemStack> onPick) {
        super(parent, onPick, Component.translatable(blocks ? "npc_assembler.picker.block_title" : "npc_assembler.picker.title"));
        this.blocks = blocks;
        this.filter = blocks ? stack -> stack.getItem() instanceof BlockItem || itemless.containsKey(stack) : stack -> true;
    }

    @Override
    protected void init() {
        // the editor stays drawn behind the picker
        parent.init(minecraft, width, height);
        if (tabs.isEmpty()) {
            buildTabs();
            tab = Mth.clamp(lastTab, 0, tabs.size() - 1);
        }
        panelW = PAD * 2 + COLS * SLOT + SCROLL_W;
        tabsPerRow = (panelW - PAD * 2 + TAB_GAP) / (TAB + TAB_GAP);
        int tabRows = (tabs.size() + tabsPerRow - 1) / tabsPerRow;
        int fixed = PAD + 12 + tabRows * (TAB + TAB_GAP) + 2 + 16 + 6 + 6 + 18 + PAD;
        rows = Mth.clamp((height - 20 - fixed) / SLOT, 3, 9);
        panelH = fixed + rows * SLOT;
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        tabsY = top + PAD + 12;
        int searchY = tabsY + tabRows * (TAB + TAB_GAP) + 2;
        gridX = left + PAD;
        gridY = searchY + 16 + 6;

        String query = search == null ? "" : search.getValue();
        search = new EditorSkin.Field(font, left + PAD, searchY, panelW - PAD * 2, 16,
                Component.translatable("npc_assembler.picker.search"));
        search.setMaxLength(50);
        search.setValue(query);
        search.setHint(Component.translatable("npc_assembler.picker.search").withStyle(ChatFormatting.GRAY));
        search.setResponder(value -> refresh());
        addRenderableWidget(search);
        setInitialFocus(search);

        int buttonY = gridY + rows * SLOT + 6;
        addRenderableWidget(new EditorSkin.SkinnedButton("button", left + panelW - PAD - 56, buttonY, 56, 18, Component.translatable("gui.cancel"), value -> onClose()));
        refresh();
    }

    private void buildTabs() {
        var level = minecraft.level;
        CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), true, level.registryAccess());
        CreativeModeTab all = CreativeModeTabs.searchTab();
        List<ItemStack> others = blocks ? BlockIcons.itemlessBlocks(itemless) : List.of();
        tabs.add(new Tab(Component.translatable("npc_assembler.picker.all"), new ItemStack(Items.COMPASS), () -> {
            List<ItemStack> items = new ArrayList<>(all.getDisplayItems());
            items.addAll(others);
            return items;
        }, false));
        for (CreativeModeTab creative : CreativeModeTabs.tabs()) {
            if (creative.getType() == CreativeModeTab.Type.CATEGORY && creative.shouldDisplay()) {
                List<ItemStack> items = new ArrayList<>(creative.getDisplayItems());
                items.removeIf(filter.negate());
                if (items.isEmpty()) {
                    continue; // nothing to pick there (filtered out)
                }
                tabs.add(new Tab(creative.getDisplayName(), creative.getIconItem(), () -> items, false));
            }
        }
        if (blocks) {
            // water, fire, portals...: blocks no item places
            tabs.add(new Tab(Component.translatable("npc_assembler.picker.other_blocks"), new ItemStack(Items.BARRIER),
                    () -> others, false));
        }
        tabs.add(new Tab(Component.translatable("npc_assembler.picker.inventory"), new ItemStack(Items.CHEST), () -> {
            List<ItemStack> items = new ArrayList<>();
            Inventory inventory = minecraft.player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (!stack.isEmpty()) {
                    items.add(stack.copy());
                }
            }
            return items;
        }, true));
    }

    private void refresh() {
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        Tab current = tabs.get(tab);
        // searching looks through every item, except on the inventory tab
        List<ItemStack> source = query.isEmpty() || current.inventory ? current.items.get() : tabs.get(0).items.get();
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : source) {
            if (!filter.test(stack)) {
                continue;
            }
            if (query.isEmpty() || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
                    || ItemData.itemId(stack).contains(query)) {
                result.add(stack);
            }
        }
        shown = result;
        scrollRow = Mth.clamp(scrollRow, 0, maxScroll());
    }

    private int maxScroll() {
        return Math.max(0, (shown.size() + COLS - 1) / COLS - rows);
    }

    private int tabX(int i) {
        return left + PAD + (i % tabsPerRow) * (TAB + TAB_GAP);
    }

    private int tabY(int i) {
        return tabsY + (i / tabsPerRow) * (TAB + TAB_GAP);
    }

    private int slotAt(double mx, double my) {
        if (mx < gridX || mx >= gridX + COLS * SLOT || my < gridY || my >= gridY + rows * SLOT) {
            return -1;
        }
        int index = ((int) (my - gridY) / SLOT + scrollRow) * COLS + (int) (mx - gridX) / SLOT;
        return index < shown.size() ? index : -1;
    }

    private int tabAt(double mx, double my) {
        for (int i = 0; i < tabs.size(); i++) {
            if (mx >= tabX(i) && mx < tabX(i) + TAB && my >= tabY(i) && my < tabY(i) + TAB) {
                return i;
            }
        }
        return -1;
    }

    private void selectTab(int index) {
        tab = Mth.clamp(index, 0, tabs.size() - 1);
        lastTab = tab;
        scrollRow = 0;
        if (search != null) {
            search.setValue(""); // calls refresh
        }
        refresh();
    }

    //? if >=1.20.2 {
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // the editor is drawn behind instead
    }
    //?}

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        parent.render(graphics, -1000, -1000, partialTick);
        graphics.flush();
        Theme theme = Theme.get();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        graphics.fill(0, 0, width, height, theme.popupShade);
        graphics.flush();
        GuiUtil.setShadowFloorHere(graphics, 0.5F); // shadows show on the dark layer only
        graphics.pose().translate(0, 0, 1);
        GuiUtil.slicedShadowed(graphics, EditorSkin.PANEL, left, top, panelW, panelH);
        graphics.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), left + PAD, top + PAD, theme.panelText, false);
        Component tabName = tabs.get(tab).name;
        graphics.drawString(font, tabName, left + panelW - PAD - font.width(tabName), top + PAD, theme.panelText, false);

        for (int i = 0; i < tabs.size(); i++) {
            int tx = tabX(i);
            int ty = tabY(i);
            EditorSkin.drawSlot(graphics, tx, ty);
            graphics.renderItem(tabs.get(i).icon, tx + 1, ty + 1);
            if (i == tab) {
                frame(graphics, tx - 1, ty - 1, TAB + 2, TAB + 2, 0xFFFFFFFF);
            }
        }

        int hovered = slotAt(mouseX, mouseY);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < COLS; col++) {
                int sx = gridX + col * SLOT;
                int sy = gridY + row * SLOT;
                EditorSkin.drawSlot(graphics, sx, sy);
                int index = (row + scrollRow) * COLS + col;
                if (index < shown.size()) {
                    ItemStack stack = shown.get(index);
                    graphics.renderItem(stack, sx + 1, sy + 1);
                    graphics.renderItemDecorations(font, stack, sx + 1, sy + 1);
                }
                if (index == hovered) {
                    graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0x80FFFFFF);
                }
            }
        }
        if (shown.isEmpty()) {
            String key = tabs.get(tab).inventory ? "npc_assembler.picker.inventory_empty" : "npc_assembler.picker.nothing";
            Component empty = Component.translatable(key);
            graphics.drawString(font, empty, gridX + 4, gridY + 5, theme.panelText, false);
        }
        int max = maxScroll();
        if (max > 0) {
            int trackX = gridX + COLS * SLOT + 2;
            int trackH = rows * SLOT;
            graphics.fill(trackX, gridY, trackX + 4, gridY + trackH, 0x40000000);
            int barH = Math.max(10, trackH * rows / (rows + max));
            int barY = gridY + (trackH - barH) * scrollRow / max;
            graphics.fill(trackX, barY, trackX + 4, barY + barH, (theme.panelText & 0xFFFFFF) | 0xE0000000);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.flush();
        // still in front of the grid's items, which are drawn 150 further forward
        if (hovered >= 0) {
            graphics.renderTooltip(font, shown.get(hovered), mouseX, mouseY);
        } else {
            int hoveredTab = tabAt(mouseX, mouseY);
            if (hoveredTab >= 0) {
                graphics.renderTooltip(font, tabs.get(hoveredTab).name, mouseX, mouseY);
            }
        }
        graphics.flush();
        graphics.pose().popPose();
    }

    private static void frame(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int clickedTab = tabAt(mx, my);
        if (clickedTab >= 0) {
            selectTab(clickedTab);
            return true;
        }
        int index = slotAt(mx, my);
        if (index >= 0) {
            pick(shown.get(index));
            return true;
        }
        int trackX = gridX + COLS * SLOT + 2;
        if (maxScroll() > 0 && mx >= trackX && mx < trackX + 4 && my >= gridY && my < gridY + rows * SLOT) {
            scrollRow = (int) Math.round((my - gridY) / (rows * SLOT) * maxScroll());
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected void pick(ItemStack stack) {
        lastPickFromInventory = tabs.get(tab).inventory;
        lastPickedBlock = itemless.containsKey(stack) ? itemless.get(stack) : BlockIcons.placedBy(stack);
        lastTab = tab;
        super.pick(stack.copy());
    }

    @Override
    protected boolean scroll(double amount) {
        scrollRow = Mth.clamp(scrollRow - (int) Math.signum(amount), 0, maxScroll());
        return true;
    }

    @Override
    public void onClose() {
        lastTab = tab;
        super.onClose();
    }
}
