package net.to0pa.npc_assembler.client.impl.editor;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.client.api.EditorSkinScreen;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import net.to0pa.npc_assembler.client.impl.KeyIcons;
import net.to0pa.npc_assembler.impl.theme.Theme;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

// A window for writing dialog text with RichText markup: toolbar with undo/redo and style buttons, the
// text box and Done (Ctrl+Z/Y/B/I/U work too). Saved on close.
@ApiStatus.Internal
public final class TextEditorScreen extends Screen implements EditorSkinScreen {
    private static final ResourceLocation FRAME = NpcAssembler.id("textures/gui/editor/ui/text_editor.png");
    private static final ResourceLocation BUTTONS = NpcAssembler.id("textures/gui/editor/ui/text_editor_buttons.png");
    private static final int FRAME_W = 327;
    private static final int FRAME_H = 204;
    private static final int BUTTONS_W = 202;
    private static final int BUTTONS_H = 32;

    private static final int TOOL_Y = 19;
    private static final int TOOL_SIZE = 16;
    // the text box, inside the dark area of the frame (no scroll bar)
    private static final int AREA_X = 8;
    private static final int AREA_Y = 41;
    private static final int AREA_W = 310;
    private static final int AREA_H = 124;
    private static final int DONE_X = 276;
    private static final int DONE_Y = 181;
    private static final int DONE_W = 44;
    private static final int DONE_H = 18;
    private static final int DONE_U = 176;
    private static final int DONE_SPRITE_W = 26;
    private static final int SPRITE_BORDER = 3;
    private static final int MAX_UNDO = 100;
    private static final long UNDO_MERGE_MILLIS = 1000;
    private static final int TITLE_COLOR = 0xFF404040;

    static final RichTextArea.Palette PALETTE =
            new RichTextArea.Palette(0xFFFFFF, 0x3A3A3A, 0x9CF0FF, 0xB8F28C, 0xFFD0D0D0, 0xCCE0E0E0);

    private enum Tool {
        UNDO(7, "undo", 'z'),
        REDO(25, "redo", 'y'),
        ITALIC(48, "italic", 'i'),
        BOLD(66, "bold", 'b'),
        UNDERLINE(84, "underline", 'u'),
        STRIKETHROUGH(102, "strikethrough", ' '),
        OBFUSCATED(120, "obfuscated", ' '),
        CLEAR(138, "clear", ' '),
        COLOR(161, "color", ' '),
        VARIABLE(285, "variable", ' '),
        TRANSLATION(303, "translation", ' ');

        final int x;
        final String key;
        final char shortcut;

        Tool(int x, String key, char shortcut) {
            this.x = x;
            this.key = key;
            this.shortcut = shortcut;
        }

        Component tooltip() {
            MutableComponent tooltip = Component.translatable("npc_assembler.editor.text." + key)
                    .append("\n")
                    .append(Component.translatable("npc_assembler.editor.text." + key + ".help").withStyle(style -> style.withColor(0xA0A0A0)));
            if (shortcut != ' ') {
                tooltip.append("\n").append(KeyIcons.icon("ctrl")).append(" + ").append(KeyIcons.icon(String.valueOf(shortcut)));
            }
            return tooltip;
        }
    }

    private final EditorScreen parent;
    private final String original;
    private final Consumer<String> onSave;
    private final RichTextArea area;
    private int left;
    private int top;
    private int lastColor = 0xFFAA00;
    private final Deque<String> undoSteps = new ArrayDeque<>();
    private final Deque<String> redoSteps = new ArrayDeque<>();
    private String lastText;
    private long lastEditTime;
    private boolean newStep = true;
    private boolean restoring;
    // Set once the player clicked or moved the cursor. The style buttons need a word to work on.
    private boolean cursorPlaced;

    public TextEditorScreen(EditorScreen parent, String text, int characterLimit, Consumer<String> onSave) {
        super(Component.translatable("npc_assembler.editor.text_editor"));
        this.parent = parent;
        this.original = text;
        this.onSave = onSave;
        Font font = Minecraft.getInstance().font;
        this.area = new RichTextArea(font, 0, 0, AREA_W, AREA_H, Component.translatable("npc_assembler.editor.text_hint"),
                Component.empty(), PALETTE) {
            @Override
            protected void renderBackground(GuiGraphics graphics) {
                // the dark area is part of text_editor.png
            }
        };
        area.setCharacterLimit(characterLimit);
        area.setValue(text);
        area.setValueListener(this::onTextChanged);
        lastText = text;
    }

    private void onTextChanged(String text) {
        if (restoring) {
            return;
        }
        long now = Util.getMillis();
        if (newStep || now - lastEditTime > UNDO_MERGE_MILLIS) {
            undoSteps.push(lastText);
            if (undoSteps.size() > MAX_UNDO) {
                undoSteps.removeLast();
            }
        }
        redoSteps.clear();
        lastText = text;
        lastEditTime = now;
        newStep = false;
    }

    private void undo() {
        stepTo(undoSteps, redoSteps);
    }

    private void redo() {
        stepTo(redoSteps, undoSteps);
    }

    // Undo/redo step: from's text replaces the current one, which goes to to. The cursor goes to the changed part's end.
    private void stepTo(Deque<String> from, Deque<String> to) {
        if (from.isEmpty()) {
            return;
        }
        String current = area.getValue();
        String text = from.pop();
        to.push(current);
        int sameEnd = 0;
        while (sameEnd < Math.min(text.length(), current.length())
                && text.charAt(text.length() - 1 - sameEnd) == current.charAt(current.length() - 1 - sameEnd)) {
            sameEnd++;
        }
        restoring = true;
        area.setText(text, text.length() - sameEnd);
        restoring = false;
        lastText = text;
        newStep = true;
        setFocused(area);
    }

    @Override
    protected void init() {
        parent.init(minecraft, width, height); // the editor stays drawn behind
        left = (width - FRAME_W) / 2;
        top = (height - FRAME_H) / 2;
        // the same text box is kept when the window comes back from the color picker
        area.setX(left + AREA_X);
        area.setY(top + AREA_Y);
        addRenderableWidget(area);
        for (Tool tool : Tool.values()) {
            addRenderableWidget(new SpriteButton(left + tool.x, top + TOOL_Y, TOOL_SIZE, TOOL_SIZE, tool.ordinal() * TOOL_SIZE,
                    tool.tooltip(), Component.empty(), button -> use(tool)));
        }
        addRenderableWidget(new SpriteButton(left + DONE_X, top + DONE_Y, DONE_W, DONE_H, DONE_U,
                Component.translatable("npc_assembler.editor.text_done.help"),
                Component.translatable("npc_assembler.editor.text_done"), button -> onClose()));
        setInitialFocus(area);
    }

    private void use(Tool tool) {
        if (tool == Tool.UNDO) {
            undo();
            return;
        }
        if (tool == Tool.REDO) {
            redo();
            return;
        }
        boolean styles = tool != Tool.VARIABLE && tool != Tool.TRANSLATION;
        if (styles && !area.hasSelection()) {
            // nothing selected: the word under the cursor, or nothing at all
            boolean onWord = cursorPlaced && (tool == Tool.CLEAR ? area.selectStyledWordAtCursor() : area.selectWordAtCursor());
            if (!onWord) {
                setFocused(area);
                return;
            }
        }
        newStep = true;
        switch (tool) {
            case ITALIC -> area.toggleWrap("*", "*");
            case BOLD -> area.toggleWrap("**", "**");
            case UNDERLINE -> area.toggleWrap("__", "__");
            case STRIKETHROUGH -> area.toggleWrap("~~", "~~");
            case OBFUSCATED -> area.toggleWrap("||", "||");
            case CLEAR -> area.clearStyles();
            case VARIABLE -> area.insertReplacement("${", "}", "player");
            case TRANSLATION -> area.insertReplacement("$<", ">", "");
            case COLOR -> {
                minecraft.setScreen(new ColorPickerScreen(this, lastColor, this::pickColor));
                return;
            }
            default -> {
                // undo and redo are handled above
            }
        }
        newStep = true;
        setFocused(area);
    }

    private void pickColor(int color) {
        lastColor = color;
        newStep = true;
        area.applyColor(String.format(Locale.ROOT, "#%06x", color));
        newStep = true;
        setFocused(area);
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
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        graphics.fill(0, 0, width, height, Theme.get().popupShade);
        graphics.flush();
        GuiUtil.setShadowFloorHere(graphics, 0.5F);
        graphics.pose().translate(0, 0, 1);
        GuiUtil.withShadow(graphics, () -> graphics.blit(FRAME, left, top, 0, 0, FRAME_W, FRAME_H, FRAME_W, FRAME_H));
        graphics.drawString(font, title, left + 7, top + 6, TITLE_COLOR, false);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.flush();
        graphics.pose().popPose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // letters are matched by what the key types (EditorScreen.isLetter), so the shortcuts follow AZERTY and other layouts
        if (hasControlDown() && !hasAltDown()) {
            if (EditorScreen.isLetter(keyCode, scanCode, 'z')) {
                if (hasShiftDown()) {
                    redo();
                } else {
                    undo();
                }
                return true;
            }
            if (EditorScreen.isLetter(keyCode, scanCode, 'y')) {
                redo();
                return true;
            }
            if (!hasShiftDown()) {
                for (Tool tool : List.of(Tool.BOLD, Tool.ITALIC, Tool.UNDERLINE)) {
                    if (EditorScreen.isLetter(keyCode, scanCode, tool.shortcut)) {
                        use(tool);
                        return true;
                    }
                }
            }
        }
        if (getFocused() == area) {
            cursorPlaced = true; // typing or moving the cursor places it
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && (mouseX < left || mouseX >= left + FRAME_W || mouseY < top || mouseY >= top + FRAME_H)) {
            onClose(); // click outside: save and close
            return true;
        }
        if (area.isMouseOver(mouseX, mouseY)) {
            cursorPlaced = true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        String text = area.getValue();
        if (!text.equals(original)) {
            parent.pushUndo();
            onSave.accept(text);
            parent.markEdited();
        }
        minecraft.setScreen(parent);
        parent.rebuildInspector();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private final class SpriteButton extends Button {
        private final int u;
        private final int spriteW;

        SpriteButton(int x, int y, int width, int height, int u, Component tooltip, Component label, OnPress onPress) {
            super(x, y, width, height, label, onPress, DEFAULT_NARRATION);
            this.u = u;
            this.spriteW = u == DONE_U ? DONE_SPRITE_W : TOOL_SIZE;
            setTooltip(Tooltip.create(tooltip));
        }

        private boolean available() {
            if (u == Tool.UNDO.ordinal() * TOOL_SIZE) {
                return !undoSteps.isEmpty();
            }
            if (u == Tool.REDO.ordinal() * TOOL_SIZE) {
                return !redoSteps.isEmpty();
            }
            return true;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int v = isHoveredOrFocused() && available() ? TOOL_SIZE : 0;
            RenderSystem.enableBlend();
            if (!available()) {
                RenderSystem.setShaderColor(0.6F, 0.6F, 0.6F, 1.0F);
            }
            drawStretched(graphics, v);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
            renderString(graphics, Minecraft.getInstance().font, 0xFFFFFFFF);
        }

        private void drawStretched(GuiGraphics graphics, int v) {
            int x = getX();
            int y = getY();
            int w = getWidth();
            int h = getHeight();
            if (w == spriteW && h == TOOL_SIZE) {
                graphics.blit(BUTTONS, x, y, u, v, w, h, BUTTONS_W, BUTTONS_H);
                return;
            }
            int b = SPRITE_BORDER;
            int innerW = spriteW - 2 * b;
            int innerH = TOOL_SIZE - 2 * b;
            int[] xs = {x, x + b, x + w - b};
            int[] ws = {b, w - 2 * b, b};
            int[] us = {u, u + b, u + spriteW - b};
            int[] uws = {b, innerW, b};
            int[] ys = {y, y + b, y + h - b};
            int[] hs = {b, h - 2 * b, b};
            int[] vs = {v, v + b, v + TOOL_SIZE - b};
            int[] vhs = {b, innerH, b};
            for (int column = 0; column < 3; column++) {
                for (int row = 0; row < 3; row++) {
                    graphics.blit(BUTTONS, xs[column], ys[row], ws[column], hs[row], us[column], vs[row],
                            uws[column], vhs[row], BUTTONS_W, BUTTONS_H);
                }
            }
        }
    }
}
