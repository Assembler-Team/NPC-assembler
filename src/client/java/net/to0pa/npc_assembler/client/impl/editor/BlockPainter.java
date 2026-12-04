package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.NpcProgram;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.client.api.BlockEditor;
import net.to0pa.npc_assembler.client.api.BlockEditors;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import net.to0pa.npc_assembler.impl.block.Dialog;
import net.to0pa.npc_assembler.impl.theme.Theme;
import org.jetbrains.annotations.ApiStatus;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
                int cy = y + EditorLayout.ROW_H;
                for (int branch = 0; branch < block.branchCount(); branch++) {
                    cy += EditorLayout.answerTop(branch) + EditorLayout.ANSWER_H;
                    drawStack(graphics, font, block.branch(branch), x + EditorLayout.BODY_INDENT, cy, program);
                    cy += EditorLayout.bodyHeight(block.branch(branch));
                }
            }
            y += EditorLayout.height(block);
        }
    }

    static void drawBlock(GuiGraphics graphics, Font font, Program block, int x, int y, NpcProgram program, boolean selected) {
        Theme theme = Theme.get();
        int w = EditorLayout.width(block);
        int h = EditorLayout.height(block);
        ResourceLocation skin = skin(block.kind());
        if (block.branchCount() > 0) {
            ResourceLocation[] shape = BlockEditors.shape(block.kind());
            int overlap = EditorLayout.OVERLAP;
            GuiUtil.slicedShadowed(graphics, look(shape[0], selected), x, y, w, EditorLayout.ROW_H + overlap);
            GuiUtil.slicedShadowed(graphics, look(shape[1], selected), x, y + EditorLayout.ROW_H, EditorLayout.ARM_W,
                    h - EditorLayout.ROW_H - EditorLayout.FOOTER_H);
            GuiUtil.slicedShadowed(graphics, look(shape[2], selected), x, y + h - EditorLayout.FOOTER_H, w, EditorLayout.FOOTER_H + overlap);
            int cy = y + EditorLayout.ROW_H;
            for (int branch = 0; branch < block.branchCount(); branch++) {
                cy += EditorLayout.answerTop(branch);
                GuiUtil.slicedShadowed(graphics, look(shape[3], selected), x, cy, w, EditorLayout.ANSWER_H + overlap);
                String text = block.branchLabel(branch).getString();
                graphics.drawString(font, font.plainSubstrByWidth(text, w - 14), x + 8, cy + 4, theme.blockText, false);
                cy += EditorLayout.ANSWER_H + EditorLayout.bodyHeight(block.branch(branch));
            }
        } else {
            GuiUtil.slicedShadowed(graphics, look(skin, selected), x, y, w, h + EditorLayout.OVERLAP);
        }
        String title = Component.translatable(block.kind().translationKey()).getString();
        int titleW = font.width(title);
        BlockEditor<Program> editor = BlockEditors.of(block);
        graphics.drawString(font, title, x + 6, y + EditorLayout.TEXT_Y, editor.textColor(theme), theme.blockTextShadow != 0);
        String summary = summary(block, program);
        boolean warn;
        try {
            warn = BlockEditors.of(block).warning(block, program);
        } catch (RuntimeException e) {
            warn = true;
        }
        graphics.drawString(font, font.plainSubstrByWidth(summary, w - titleW - 18), x + titleW + 12, y + EditorLayout.TEXT_Y,
                warn ? theme.colorWarning : editor.summaryColor(theme), false);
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
