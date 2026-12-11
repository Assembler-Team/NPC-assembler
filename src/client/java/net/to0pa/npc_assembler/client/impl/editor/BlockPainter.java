package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.client.gui.Font;
import net.minecraft.core.HolderLookup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.ExternalSetting;
import net.to0pa.npc_assembler.api.NpcProgram;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.api.ValueBlock;
import net.to0pa.npc_assembler.impl.block.SlotValue;
import net.to0pa.npc_assembler.impl.block.BlockValue;
import net.minecraft.world.item.ItemStack;
import net.to0pa.npc_assembler.client.api.BlockEditor;
import net.to0pa.npc_assembler.client.api.BlockEditors;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import net.to0pa.npc_assembler.client.impl.Slice;
import net.to0pa.npc_assembler.impl.block.Dialog;
import net.to0pa.npc_assembler.impl.theme.Theme;
import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

// Draws editor blocks. Blocks are drawn top to bottom, so a block's top hole shows the bump of the
// block above. Every skin is cut per its .png.mcmeta (see Slice).
@ApiStatus.Internal
public final class BlockPainter {
    public static final ResourceLocation BASE = tex("block_base");
    public static final ResourceLocation DIALOG_OPEN = tex("block_dialog_developped");
    public static final ResourceLocation DIALOG_ARM = tex("block_dialog_arm");
    public static final ResourceLocation DIALOG_FOOTER = tex("block_dialog_footer");
    public static final ResourceLocation ANSWER = tex("block_answer");
    public static final ResourceLocation UNKNOWN = tex("block_unknown");
    public static final ResourceLocation DROP_LINE = tex("drop_line");
    // the hole of an external setting: outline and shading (transparent inside), and a mask of its inside
    public static final ResourceLocation HOLE = tex("value_hole");
    public static final ResourceLocation HOLE_INSIDE = tex("value_hole_inside");
    // the hole's shading, as white masks tinted with the shading colors of the block the hole is in
    public static final ResourceLocation HOLE_DARK = tex("value_hole_dark");
    public static final ResourceLocation HOLE_LIGHT = tex("value_hole_light");
    private static final Map<ResourceLocation, ResourceLocation> SELECTED = new HashMap<>();

    private BlockPainter() {}

    private static ResourceLocation tex(String name) {
        return NpcAssembler.id("textures/gui/editor/" + name + ".png");
    }

    static ResourceLocation skin(BlockKind kind) {
        return BlockEditors.texture(kind);
    }

    static void drawHat(GuiGraphics graphics, Font font, NpcProgram program, int x, int y, boolean selected) {
        Theme theme = Theme.get();
        GuiUtil.slicedShadowed(graphics, look(BASE, selected), x, y, EditorLayout.BLOCK_W, EditorLayout.HAT_H + EditorLayout.OVERLAP);
        graphics.drawString(font, Component.translatable("npc_assembler.editor.base"), x + 6, y + 6, theme.blockText, theme.blockTextShadow != 0);
        graphics.fill(x + 6, y + 18, x + 14, y + 26, 0xFF000000);
        graphics.fill(x + 7, y + 19, x + 13, y + 25, 0xFF000000 | program.info.nameColor);
        graphics.drawString(font, font.plainSubstrByWidth(program.info.name, EditorLayout.BLOCK_W - 24), x + 18, y + 18,
                theme.blockText, theme.blockTextShadow != 0);
    }

    static void drawStack(GuiGraphics graphics, Font font, List<Program> stack, int x, int y, NpcProgram program) {
        for (Program block : stack) {
            drawBlock(graphics, font, block, x, y, program, false);
            graphics.flush();
            if (block.branchCount() > 0) {
                int cy = y + EditorLayout.headerHeight(block);
                for (int branch = 0; branch < block.branchCount(); branch++) {
                    cy += EditorLayout.answerTop(branch) + EditorLayout.answerHeight(block, branch);
                    drawStack(graphics, font, block.branch(branch), x + EditorLayout.BODY_INDENT, cy, program);
                    cy += EditorLayout.bodyHeight(block.branch(branch));
                }
            }
            y += EditorLayout.height(block);
        }
    }

    static void drawBlock(GuiGraphics graphics, Font font, Program block, int x, int y, NpcProgram program, boolean selected) {
        Theme theme = Theme.get();
        if (block instanceof ValueBlock<?> value) {
            drawValue(graphics, font, value, x, y, selected, true);
            return;
        }
        int w = EditorLayout.width(block);
        int h = EditorLayout.height(block);
        ResourceLocation skin = skin(block.kind());
        if (block.branchCount() > 0) {
            ResourceLocation[] shape = BlockEditors.shape(block.kind());
            int overlap = EditorLayout.OVERLAP;
            int header = EditorLayout.headerHeight(block);
            GuiUtil.slicedShadowed(graphics, look(shape[0], selected), x, y, w, header + overlap);
            GuiUtil.slicedShadowed(graphics, look(shape[1], selected), x, y + header, EditorLayout.ARM_W,
                    h - header - EditorLayout.FOOTER_H);
            GuiUtil.slicedShadowed(graphics, look(shape[2], selected), x, y + h - EditorLayout.FOOTER_H, w, EditorLayout.FOOTER_H + overlap);
            int cy = y + header;
            for (int branch = 0; branch < block.branchCount(); branch++) {
                cy += EditorLayout.answerTop(branch);
                int barH = EditorLayout.answerHeight(block, branch);
                GuiUtil.slicedShadowed(graphics, look(shape[3], selected), x, cy, w, barH + overlap);
                List<List<ExternalSetting<?>>> barLines = block.externalLines(branch);
                if (barLines.isEmpty()) {
                    String text = block.branchLabel(branch).getString();
                    graphics.drawString(font, font.plainSubstrByWidth(text, w - 14), x + EditorLayout.BAR_TEXT_X, cy + 4, theme.blockText, false);
                } else {
                    // the bar's setting is external: its name, then its hole (drawn after the bar's text color)
                    graphics.flush();
                    drawLineList(graphics, font, block, barLines, x + EditorLayout.BAR_TEXT_X,
                            x + EditorLayout.barHoleColumn(block, branch), cy + EditorLayout.BAR_LINE_TOP, theme.blockText, false);
                }
                cy += barH + EditorLayout.bodyHeight(block.branch(branch));
            }
        } else {
            GuiUtil.slicedShadowed(graphics, look(skin, selected), x, y, w, h + EditorLayout.OVERLAP);
        }
        String title = Component.translatable(block.kind().translationKey()).getString();
        int titleW = font.width(title);
        BlockEditor<Program> editor = BlockEditors.of(block);
        graphics.drawString(font, title, x + 6, y + EditorLayout.TEXT_Y, editor.textColor(theme), theme.blockTextShadow != 0);
        // the summary repeats the settings, so it is hidden once a setting is external (its value is on the block)
        String summary = block.hasExternal() ? "" : summary(block, program);
        boolean warn;
        try {
            warn = BlockEditors.of(block).warning(block, program);
        } catch (RuntimeException e) {
            warn = true;
        }
        graphics.drawString(font, font.plainSubstrByWidth(summary, w - titleW - 18), x + titleW + 12, y + EditorLayout.TEXT_Y,
                warn ? theme.colorWarning : editor.summaryColor(theme), false);
        drawLines(graphics, font, block, x, y, program, editor.textColor(theme));
    }

    // The external settings' lines: the line's name, then its holes. A value block sits on its hole, whose
    // outline it overlaps (the hole's shading still shows around it).
    private static void drawLines(GuiGraphics graphics, Font font, Program block, int x, int y, NpcProgram program, int color) {
        List<List<ExternalSetting<?>>> lines = block.externalLines();
        if (!lines.isEmpty()) {
            drawLineList(graphics, font, block, lines, x + EditorLayout.LINE_TEXT_X, x + EditorLayout.holeColumn(block),
                    y + EditorLayout.linesTop(), color, Theme.get().blockTextShadow != 0);
        }
    }

    // Lines of holes: each line's name at textX, its holes from column, the first line at top, each next one below.
    private static void drawLineList(GuiGraphics graphics, Font font, Program block, List<List<ExternalSetting<?>>> lines,
                                     int textX, int column, int top, int color, boolean shadow) {
        int nextY = top;
        for (List<ExternalSetting<?>> line : lines) {
            int lineY = nextY;
            nextY += EditorLayout.lineHeight(line);
            graphics.drawString(font, EditorLayout.lineLabel(line), textX, lineY + EditorLayout.labelTop(line), color, shadow);
            int holeX = column;
            for (ExternalSetting<?> setting : line) {
                int w = EditorLayout.slotWidth(block, setting);
                ValueBlock<?> value = block.input(setting.key());
                drawHole(graphics, block, holeX, lineY, w, EditorLayout.holeHeight(setting), false);
                if (value != null) {
                    // no drop shadow in a hole: it would cover the hole's shading
                    drawValue(graphics, font, value, holeX, lineY + 1, false, false);
                    graphics.flush();
                }
                holeX += w + EditorLayout.SLOT_GAP;
            }
        }
        graphics.flush();
    }

    // A hole w wide: see-through (the canvas pattern inside), the outline around. highlighted = a value block is about
    // to drop in. The canvas pattern is drawn in canvas units, so x and y must be canvas coordinates.
    static void drawHole(GuiGraphics graphics, Program owner, int x, int y, int w, int h, boolean highlighted) {
        int texW = EditorLayout.HOLE_TEX_W;
        int stretch = w - texW;
        int[][] rows = holeRows(h);
        graphics.flush();
        Slice tile = Slice.of(EditorSkin.BACKGROUND);
        int tw = Math.max(1, tile.width);
        int th = Math.max(1, tile.height);
        for (int[] run : holeInside()) {
            int px0 = x + run[0];
            int end = px0 + run[2] + stretch;
            for (int[] part : rows) {
                if (run[1] < part[1] || run[1] >= part[1] + part[2]) {
                    continue;
                }
                // the texture row run[1] lands on these hole rows
                int first = part[0] + (part[2] == part[3] ? run[1] - part[1] : 0);
                int count = part[2] == part[3] ? 1 : part[3];
                for (int row = first; row < first + count; row++) {
                    int py = y + row;
                    int v = Math.floorMod(py, th);
                    int px = px0;
                    while (px < end) {
                        int u = Math.floorMod(px, tw);
                        int len = Math.min(end - px, tw - u);
                        graphics.blit(EditorSkin.BACKGROUND, px, py, u, v, len, 1, tw, th);
                        px += len;
                    }
                }
            }
        }
        graphics.flush();
        RenderSystem.enableBlend();
        int[] shading = shading(skin(owner.kind()));
        blitHole(graphics, HOLE_DARK, x, y, w, rows, shading[0]);
        blitHole(graphics, HOLE_LIGHT, x, y, w, rows, shading[1]);
        blitHole(graphics, look(HOLE, highlighted), x, y, w, rows, 0xFFFFFF);
        RenderSystem.disableBlend();
    }

    // How the hole texture's rows make a hole h tall: {to row, from row, rows, drawn rows}. A taller hole (for the
    // item slot value blocks) repeats plain rows (2 and 15, no shading in them) above and below the notch.
    private static int[][] holeRows(int h) {
        int texH = EditorLayout.HOLE_H;
        int extra = Math.max(0, h - texH);
        if (extra == 0) {
            return new int[][]{{0, 0, texH, texH}};
        }
        int above = extra / 2;
        int below = extra - above;
        return new int[][]{
                {0, 0, 3, 3},
                {3, 2, 1, above},
                {3 + above, 3, 13, 13},
                {16 + above, 15, 1, below},
                {16 + extra, 16, 2, 2}};
    }

    // One layer of the hole, w wide, tinted: 3 columns (the left 5 columns, the middle column stretched, the right
    // 5 columns), each in the row parts of holeRows.
    private static void blitHole(GuiGraphics graphics, ResourceLocation tex, int x, int y, int w, int[][] rows, int rgb) {
        int texW = EditorLayout.HOLE_TEX_W;
        int texH = EditorLayout.HOLE_H;
        int side = 5;
        RenderSystem.setShaderColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, 1.0F);
        for (int[] part : rows) {
            int py = y + part[0];
            graphics.blit(tex, x, py, side, part[3], 0, part[1], side, part[2], texW, texH);
            if (w > side * 2) {
                graphics.blit(tex, x + side, py, w - side * 2, part[3], side, part[1], 1, part[2], texW, texH);
            }
            graphics.blit(tex, x + w - side, py, side, part[3], texW - side, part[1], side, part[2], texW, texH);
        }
        graphics.flush();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static final Map<ResourceLocation, int[]> SHADING = new HashMap<>();

    // {dark, light} shading colors (0xRRGGBB) of a block skin: of its opaque colors other than black, the most
    // used is the fill; of the next two, the darker is the shade and the lighter the highlight.
    private static int[] shading(ResourceLocation skin) {
        return SHADING.computeIfAbsent(skin, texture -> {
            int[] fallback = {0xE59B10, 0xFBF7B7};
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture);
                 NativeImage image = NativeImage.read(in)) {
                Map<Integer, Integer> counts = new HashMap<>();
                for (int py = 0; py < image.getHeight(); py++) {
                    for (int px = 0; px < image.getWidth(); px++) {
                        int abgr = image.getPixelRGBA(px, py);
                        int rgb = (abgr & 0xFF) << 16 | (abgr >> 8 & 0xFF) << 8 | (abgr >> 16 & 0xFF);
                        if (abgr >>> 24 == 255 && rgb != 0) {
                            counts.merge(rgb, 1, Integer::sum);
                        }
                    }
                }
                List<Integer> colors = new ArrayList<>(counts.keySet());
                colors.sort((a, b) -> counts.get(b) - counts.get(a));
                if (colors.size() < 3) {
                    return fallback;
                }
                int one = colors.get(1);
                int two = colors.get(2);
                return luminance(one) <= luminance(two) ? new int[]{one, two} : new int[]{two, one};
            } catch (IOException | RuntimeException e) {
                NpcAssembler.LOGGER.warn("Could not read the shading of {}", texture, e);
                return fallback;
            }
        });
    }

    private static int luminance(int rgb) {
        return (rgb >> 16 & 0xFF) * 299 + (rgb >> 8 & 0xFF) * 587 + (rgb & 0xFF) * 114;
    }

    private static List<int[]> holeInside;

    // The inside of the hole, from value_hole_inside.png: one {x, y, length} run per opaque stretch of a row.
    private static List<int[]> holeInside() {
        if (holeInside == null) {
            List<int[]> runs = new ArrayList<>();
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(HOLE_INSIDE);
                 NativeImage image = NativeImage.read(in)) {
                for (int row = 0; row < image.getHeight(); row++) {
                    int start = -1;
                    for (int col = 0; col <= image.getWidth(); col++) {
                        boolean inside = col < image.getWidth() && alpha(image, col, row) > 0;
                        if (inside && start < 0) {
                            start = col;
                        } else if (!inside && start >= 0) {
                            runs.add(new int[]{start, row, col - start});
                            start = -1;
                        }
                    }
                }
            } catch (IOException e) {
                NpcAssembler.LOGGER.warn("Could not read {}", HOLE_INSIDE, e);
            }
            holeInside = runs;
        }
        return holeInside;
    }

    private static int alpha(NativeImage image, int x, int y) {
        return image.getPixelRGBA(x, y) >>> 24; // alpha is the top byte in either channel order
    }

    // Forgets the hole shape (resource reload).
    public static void clearHoleCache() {
        holeInside = null;
        SHADING.clear();
    }

    private static void drawValue(GuiGraphics graphics, Font font, ValueBlock<?> value, int x, int y, boolean selected, boolean shadow) {
        Theme theme = Theme.get();
        int w = EditorLayout.valueWidth(value);
        int h = EditorLayout.valueHeight(value);
        if (shadow) {
            GuiUtil.slicedShadowed(graphics, look(skin(value.kind()), selected), x, y, w, h);
        } else {
            GuiUtil.sliced(graphics, look(skin(value.kind()), selected), x, y, w, h);
        }
        if (value instanceof SlotValue slot) {
            // the item in the slot, no text
            ItemStack icon = slot instanceof BlockValue ? BlockIcons.icon(slot.item.id) : slot.item.stack(registries());
            graphics.renderItem(icon, x + EditorLayout.SLOT_ITEM_X, y + EditorLayout.SLOT_ITEM_Y);
            return;
        }
        BlockEditor<Program> editor = BlockEditors.of(value);
        graphics.drawString(font, valueText(value), x + EditorLayout.VALUE_TEXT_X, y + EditorLayout.VALUE_TEXT_Y,
                editor.textColor(theme), theme.blockTextShadow != 0);
    }

    private static HolderLookup.Provider registries() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? HolderLookup.Provider.create(Stream.empty()) : minecraft.level.registryAccess();
    }

    // What a value block shows: its editor's summary (the value), or its name when the summary is empty.
    static String valueText(ValueBlock<?> value) {
        String text = summary(value, null);
        return text.isEmpty() ? Component.translatable(value.kind().translationKey()).getString() : text;
    }

    static String summary(Program block, NpcProgram program) {
        try {
            String summary = BlockEditors.of(block).summary(block, program);
            return summary == null ? "" : summary;
        } catch (RuntimeException e) {
            return e.toString();
        }
    }

    private static final Map<String, Dialog> DIALOGS = new HashMap<>();
    private static NpcProgram indexed;
    private static long indexedFrame = -1;
    private static long frame;
    private static boolean drawing;

    static void newFrame() {
        frame++;
        drawing = true;
    }

    static void endFrame() {
        drawing = false;
    }

    static Optional<Dialog> findDialog(NpcProgram program, String id) {
        if (id == null) {
            return Optional.empty();
        }
        if (!drawing) {
            for (Dialog dialog : program.dialogs()) {
                if (dialog.id.equals(id)) {
                    return Optional.of(dialog);
                }
            }
            return Optional.empty();
        }
        if (indexed != program || indexedFrame != frame) {
            DIALOGS.clear();
            for (Dialog dialog : program.dialogs()) {
                DIALOGS.putIfAbsent(dialog.id, dialog);
            }
            indexed = program;
            indexedFrame = frame;
        }
        return Optional.ofNullable(DIALOGS.get(id));
    }

    private static ResourceLocation look(ResourceLocation tex, boolean selected) {
        return selected ? SELECTED.computeIfAbsent(tex, texture -> ResourceLocation.tryParse(
                texture.getNamespace() + ":" + texture.getPath().replace(".png", "_selected.png"))) : tex;
    }
}
