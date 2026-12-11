package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.to0pa.npc_assembler.api.ExternalSetting;
import net.to0pa.npc_assembler.api.NpcProgram;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.api.ValueBlock;
import net.to0pa.npc_assembler.impl.block.SlotValue;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;

// Computes block positions on the canvas and drop targets. Rebuilt every frame.
@ApiStatus.Internal
final class EditorLayout {
    static final int BLOCK_W = 170;
    static final int HAT_H = 30;
    static final int ROW_H = 22;
    static final int ANSWER_H = 16;
    static final int ARM_W = 12;
    static final int TEXT_Y = 9;
    // How far right blocks inside an answer start (one pixel less than the arm's inner edge).
    static final int BODY_INDENT = 10;
    static final int OVERLAP = 1;
    static final int FOOTER_H = 8;
    static final int EMPTY_SLOT_H = 14;
    static final int ANSWER_GAP = 3;
    // External settings: one line each under the block's title, with a hole for a value block.
    static final int LINE_H = 20;
    static final int LINES_BOTTOM = 3;
    static final int LINE_TEXT_X = 11;
    static final int LINE_TEXT_Y = 5;
    static final int HOLE_GAP = 9;
    // the hole texture's width (value_hole.png); an empty hole is drawn as wide as the narrowest value block
    static final int HOLE_TEX_W = 37;
    static final int HOLE_W = 39;
    // between two holes on the same line (after the first one's bump)
    static final int SLOT_GAP = 4;
    // on an output's bar: where its text starts, and the top of its holes from the bar's top
    static final int BAR_TEXT_X = 8;
    static final int BAR_LINE_TOP = 1;
    static final int HOLE_H = 18;
    static final int VALUE_H = 16;
    static final int VALUE_MIN_W = 39;
    // value blocks with an item slot (Block, Item): fixed size, the 16x16 item at (SLOT_ITEM_X, SLOT_ITEM_Y);
    static final int SLOT_VALUE_W = 36;
    static final int SLOT_VALUE_H = 24;
    static final int SLOT_ITEM_X = 10;
    static final int SLOT_ITEM_Y = 4;
    // their holes are taller by SLOT_EXTRA_H (the hole's straight parts above and below the notch stretched),
    // and so are the lines with such a hole
    static final int SLOT_EXTRA_H = SLOT_VALUE_H - VALUE_H;
    static final int SLOT_LINE_H = LINE_H + SLOT_EXTRA_H;
    static final int VALUE_TEXT_X = 9;
    static final int VALUE_TEXT_Y = 4;

    // While dragging over a gap, blocks under it move down by the stack's height (drawing only).
    private static List<Program> gapList;
    private static int gapIndex;
    private static int gapHeight;

    // hole: set for a value block sitting in the hole of an external setting (list is null then)
    record BlockNode(Program block, List<Program> list, int index, int x, int y, int w, int h, HoleNode hole) {
        BlockNode(Program block, List<Program> list, int index, int x, int y, int w, int h) {
            this(block, list, index, x, y, w, h, null);
        }

        boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    // The hole of an external setting, at the top-left of its outline (shading included).
    record HoleNode(Program owner, ExternalSetting<?> setting, int x, int y, int w, int h) {
        boolean accepts(ValueBlock<?> value) {
            return owner.input(setting.key()) == null && value.valueType() == setting.type();
        }
    }

    record AnswerNode(Program block, int answer, int x, int y, int w, int h) {
        boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    record DropTarget(List<Program> list, int index, int x, int y) {
    }

    final List<BlockNode> blocks = new ArrayList<>();
    final List<AnswerNode> answers = new ArrayList<>();
    final List<DropTarget> targets = new ArrayList<>();
    final List<HoleNode> holes = new ArrayList<>();
    int hatX;
    int hatY;

    static EditorLayout of(NpcProgram program) {
        EditorLayout layout = new EditorLayout();
        layout.hatX = program.baseX;
        layout.hatY = program.baseY;
        layout.layoutList(program.script, program.baseX, program.baseY + HAT_H, true);
        for (NpcProgram.LooseStack stack : program.loose) {
            layout.layoutList(stack.blocks, stack.x, stack.y, false);
        }
        return layout;
    }

    static EditorLayout withGap(NpcProgram program, DropTarget target, int height) {
        gapList = target == null ? null : target.list();
        gapIndex = target == null ? 0 : target.index();
        gapHeight = target == null ? 0 : height;
        return of(program);
    }

    static void clearGap() {
        gapList = null;
        gapHeight = 0;
    }

    static int answerTop(int answer) {
        return answer == 0 ? 0 : ANSWER_GAP;
    }

    private static int gapIn(List<Program> list) {
        return list == gapList && gapList != null ? gapHeight : 0;
    }

    boolean hatContains(double px, double py) {
        return px >= hatX && px < hatX + BLOCK_W && py >= hatY && py < hatY + HAT_H;
    }

    private int layoutList(List<Program> list, int x, int y, boolean targetAtStart) {
        if (targetAtStart) {
            targets.add(new DropTarget(list, 0, x, y));
        }
        for (int i = 0; i < list.size(); i++) {
            if (list == gapList && i == gapIndex) {
                y += gapHeight;
            }
            Program block = list.get(i);
            int h = layoutBlock(block, list, i, x, y);
            y += h;
            if (!block.isCap()) {
                targets.add(new DropTarget(list, i + 1, x, y));
            }
        }
        return y;
    }

    private int layoutBlock(Program block, List<Program> list, int index, int x, int y) {
        int h = height(block);
        int w = width(block);
        blocks.add(new BlockNode(block, list, index, x, y, w, h));
        layoutHoles(block, x, y);
        if (block.branchCount() > 0) {
            int cy = y + headerHeight(block);
            for (int branch = 0; branch < block.branchCount(); branch++) {
                cy += answerTop(branch);
                int barH = answerHeight(block, branch);
                answers.add(new AnswerNode(block, branch, x, cy, w, barH));
                layoutLineHoles(block, block.externalLines(branch), x + barHoleColumn(block, branch), cy + BAR_LINE_TOP);
                cy += barH;
                List<Program> body = block.branch(branch);
                layoutList(body, x + BODY_INDENT, cy, true);
                cy += bodyHeight(body);
            }
        }
        return h;
    }

    // The holes of the block's external settings, and the value blocks in them (after the block, so they are
    // found first by clicks and drawn on top).
    private void layoutHoles(Program block, int x, int y) {
        layoutLineHoles(block, block.externalLines(), x + holeColumn(block), y + linesTop());
    }

    // Holes of some lines, the first line at top, each next one below the previous (see lineHeight).
    private void layoutLineHoles(Program block, List<List<ExternalSetting<?>>> lines, int column, int top) {
        int lineY = top;
        for (List<ExternalSetting<?>> line : lines) {
            int holeX = column;
            int holeY = lineY;
            lineY += lineHeight(line);
            for (ExternalSetting<?> setting : line) {
                int w = slotWidth(block, setting);
                HoleNode hole = new HoleNode(block, setting, holeX, holeY, w, holeHeight(setting));
                holes.add(hole);
                ValueBlock<?> value = block.input(setting.key());
                if (value != null) {
                    int valueY = hole.y() + 1;
                    blocks.add(new BlockNode(value, null, -1, hole.x(), valueY, w, valueHeight(value), hole));
                    layoutHoles(value, hole.x(), valueY);
                }
                holeX += w + SLOT_GAP;
            }
        }
    }

    // Height of the bar of output branch: taller while it shows holes (e.g. an external answer).
    static int answerHeight(Program block, int branch) {
        List<List<ExternalSetting<?>>> lines = block.externalLines(branch);
        return lines.isEmpty() ? ANSWER_H : linesSpan(lines);
    }

    // Height of a line of holes: taller when it has a hole for an item slot value block (Block, Item).
    static int lineHeight(List<ExternalSetting<?>> line) {
        return hasSlotHole(line) ? SLOT_LINE_H : LINE_H;
    }

    // Where a line's label is, from the line's top: centred on the line's holes.
    static int labelTop(List<ExternalSetting<?>> line) {
        return LINE_TEXT_Y + (hasSlotHole(line) ? SLOT_EXTRA_H / 2 : 0);
    }

    // Height of a setting's hole: taller for an item slot value block (Block, Item).
    static int holeHeight(ExternalSetting<?> setting) {
        return SlotValue.isSlotType(setting.type()) ? HOLE_H + SLOT_EXTRA_H : HOLE_H;
    }

    private static boolean hasSlotHole(List<ExternalSetting<?>> line) {
        for (ExternalSetting<?> setting : line) {
            if (SlotValue.isSlotType(setting.type())) {
                return true;
            }
        }
        return false;
    }

    static int linesSpan(List<List<ExternalSetting<?>>> lines) {
        int h = 0;
        for (List<ExternalSetting<?>> line : lines) {
            h += lineHeight(line);
        }
        return h;
    }

    // Where the holes on an output's bar start, from the block's left.
    static int barHoleColumn(Program block, int branch) {
        return BAR_TEXT_X + labelsWidth(block.externalLines(branch)) + HOLE_GAP - 3;
    }

    // How wide a setting's hole is: as wide as the value block in it, so their outlines overlap.
    static int slotWidth(Program block, ExternalSetting<?> setting) {
        if (SlotValue.isSlotType(setting.type())) {
            return SLOT_VALUE_W; // the item slot value blocks have one size
        }
        ValueBlock<?> value = block.input(setting.key());
        return value != null ? Math.max(HOLE_W, valueWidth(value)) : HOLE_W;
    }

    // The width of a whole line of holes.
    static int lineWidth(Program block, List<ExternalSetting<?>> line) {
        int w = -SLOT_GAP;
        for (ExternalSetting<?> setting : line) {
            w += slotWidth(block, setting) + SLOT_GAP;
        }
        return w;
    }

    // Top of the first external line, from the block's top.
    static int linesTop() {
        return ROW_H - 1; // the hole's shading reaches 1 px into the title row
    }

    // Height of the external lines (0 when no setting is external).
    static int linesHeight(Program block) {
        List<List<ExternalSetting<?>>> lines = block.externalLines();
        return lines.isEmpty() ? 0 : linesSpan(lines) + LINES_BOTTOM;
    }

    // The title row plus the external lines: where the body (or the first output) starts.
    static int headerHeight(Program block) {
        return ROW_H + linesHeight(block);
    }

    // A line shows the name of its first setting.
    static Component lineLabel(List<ExternalSetting<?>> line) {
        ExternalSetting<?> first = line.get(0);
        return first.argument() == null ? Component.translatable(first.translationKey())
                : Component.translatable(first.translationKey(), first.argument());
    }

    // Where the holes start, from the block's left: after the longest line label, so the holes line up.
    static int holeColumn(Program block) {
        return LINE_TEXT_X + labelsWidth(block.externalLines()) + HOLE_GAP;
    }

    private static int labelsWidth(List<List<ExternalSetting<?>>> lines) {
        int text = 0;
        for (List<ExternalSetting<?>> line : lines) {
            text = Math.max(text, Minecraft.getInstance().font.width(lineLabel(line)));
        }
        return text;
    }

    static int valueWidth(ValueBlock<?> value) {
        if (value instanceof SlotValue) {
            return SLOT_VALUE_W;
        }
        return Math.max(VALUE_MIN_W, Minecraft.getInstance().font.width(BlockPainter.valueText(value)) + VALUE_TEXT_X * 2 + 2);
    }

    static int valueHeight(ValueBlock<?> value) {
        return value instanceof SlotValue ? SLOT_VALUE_H : VALUE_H;
    }

    static int height(Program block) {
        if (block instanceof ValueBlock<?> value) {
            return valueHeight(value);
        }
        if (block.branchCount() > 0) {
            // the footer gets the same gap as the answer bars, to clear the bump of the block above
            int h = headerHeight(block) + ANSWER_GAP + FOOTER_H;
            for (int branch = 0; branch < block.branchCount(); branch++) {
                h += answerTop(branch) + answerHeight(block, branch) + bodyHeight(block.branch(branch));
            }
            return h;
        }
        return headerHeight(block);
    }

    static int width(Program block) {
        if (block instanceof ValueBlock<?> value) {
            return valueWidth(value);
        }
        int w = BLOCK_W;
        List<List<ExternalSetting<?>>> lines = block.externalLines();
        if (!lines.isEmpty()) {
            int column = holeColumn(block);
            for (List<ExternalSetting<?>> line : lines) {
                w = Math.max(w, column + lineWidth(block, line) + 8);
            }
        }
        for (int branch = 0; branch < block.branchCount(); branch++) {
            List<List<ExternalSetting<?>>> barLines = block.externalLines(branch);
            if (!barLines.isEmpty()) {
                int column = barHoleColumn(block, branch);
                for (List<ExternalSetting<?>> line : barLines) {
                    w = Math.max(w, column + lineWidth(block, line) + 8);
                }
            }
            for (Program child : block.branch(branch)) {
                w = Math.max(w, BODY_INDENT + width(child) + 4);
            }
        }
        return w;
    }

    static int bodyHeight(List<Program> body) {
        int h = 0;
        for (Program block : body) {
            h += height(block);
        }
        return Math.max(EMPTY_SLOT_H, h + gapIn(body));
    }

    static int stackHeight(List<Program> stack) {
        int h = gapIn(stack);
        for (Program block : stack) {
            h += height(block);
        }
        return h;
    }
}
