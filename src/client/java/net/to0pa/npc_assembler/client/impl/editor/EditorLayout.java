package net.to0pa.npc_assembler.client.impl.editor;

import net.to0pa.npc_assembler.api.NpcProgram;
import net.to0pa.npc_assembler.api.Program;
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

    // While dragging over a gap, blocks under it move down by the stack's height (drawing only).
    private static List<Program> gapList;
    private static int gapIndex;
    private static int gapHeight;

    record BlockNode(Program block, List<Program> list, int index, int x, int y, int w, int h) {
        boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    record AnswerNode(Program block, int answer, int x, int y, int w) {
        boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + ANSWER_H;
        }
    }

    record DropTarget(List<Program> list, int index, int x, int y) {
    }

    final List<BlockNode> blocks = new ArrayList<>();
    final List<AnswerNode> answers = new ArrayList<>();
    final List<DropTarget> targets = new ArrayList<>();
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
        if (block.branchCount() > 0) {
            int cy = y + ROW_H;
            for (int branch = 0; branch < block.branchCount(); branch++) {
                cy += answerTop(branch);
                answers.add(new AnswerNode(block, branch, x, cy, w));
                cy += ANSWER_H;
                List<Program> body = block.branch(branch);
                layoutList(body, x + BODY_INDENT, cy, true);
                cy += bodyHeight(body);
            }
        }
        return h;
    }

    static int height(Program block) {
        if (block.branchCount() > 0) {
            // the footer gets the same gap as the answer bars, to clear the bump of the block above
            int h = ROW_H + ANSWER_GAP + FOOTER_H;
            for (int branch = 0; branch < block.branchCount(); branch++) {
                h += answerTop(branch) + ANSWER_H + bodyHeight(block.branch(branch));
            }
            return h;
        }
        return ROW_H;
    }

    static int width(Program block) {
        int w = BLOCK_W;
        for (int branch = 0; branch < block.branchCount(); branch++) {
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
