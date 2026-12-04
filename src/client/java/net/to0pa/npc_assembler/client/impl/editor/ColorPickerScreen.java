package net.to0pa.npc_assembler.client.impl.editor;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.client.api.EditorSkinScreen;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import net.to0pa.npc_assembler.impl.theme.Theme;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

// A Photoshop-style color picker over the editor (or over another window such as the text editor).
@ApiStatus.Internal
public final class ColorPickerScreen extends Screen implements EditorSkinScreen {
    private static final ResourceLocation FRAME = NpcAssembler.id("textures/gui/editor/ui/color_picker.png");
    private static final ResourceLocation SELECTORS = NpcAssembler.id("textures/gui/editor/ui/color_selectors.png");
    private static final int FRAME_W = 158;
    private static final int FRAME_H = 175;
    private static final int SELECTORS_W = 10;
    private static final int SELECTORS_H = 19;

    // the dark wells of color_picker.png, relative to its top left corner
    private static final int SQUARE_X = 10;
    private static final int SQUARE_Y = 17;
    private static final int SQUARE_SIZE = 112;
    private static final int BAR_X = 132;
    private static final int BAR_Y = 17;
    private static final int BAR_W = 12;
    private static final int BAR_H = 112;
    private static final int ARROW_X = 145;
    private static final int ARROW_W = 8;

    // sprites in color_selectors.png
    private static final int RING_SIZE = 4;
    private static final int RING_BLACK_V = 1;
    private static final int RING_WHITE_V = 6;
    private static final int ARROW_U = 1;
    private static final int ARROW_V = 13;
    private static final int ARROW_H = 5;

    private static final int TITLE_COLOR = 0xFF404040;
    private static final int FIELD_H = 16;
    // history row: the last confirmed colors, click one to pick it again
    private static final int HISTORY_X = 6;
    private static final int HISTORY_Y = 136;
    private static final int HISTORY_SIZE = 12;
    private static final int HISTORY_PITCH = 15;
    private static final int EMPTY_SLOT = 0xFF464646;
    // bottom strip: old/new color comparison, "#", hex box, Ok button
    private static final int BOTTOM_Y = 154;
    private static final int COMPARE_X = 6;
    private static final int COMPARE_W = 34;
    private static final int HASH_X = 44;
    private static final int HEX_X = 50;
    private static final int HEX_W = 66;
    private static final int OK_X = 122;
    private static final int OK_W = 29;

    private enum Drag {NONE, SQUARE, HUE}

    private final Screen parent;
    private final IntConsumer onPick;
    private final int oldColor;
    private float hue;
    private float saturation;
    private float brightness;
    private Drag drag = Drag.NONE;
    private EditorSkin.Field hexField;
    private boolean writingHex;
    private int left;
    private int top;

    public ColorPickerScreen(Screen parent, int startColor, IntConsumer onPick) {
        super(Component.translatable("npc_assembler.editor.color_picker"));
        this.parent = parent;
        this.onPick = onPick;
        this.oldColor = startColor & 0xFFFFFF;
        setFromRgb(startColor);
    }

    @Override
    protected void init() {
        parent.init(minecraft, width, height); // the editor stays drawn behind
        left = (width - FRAME_W) / 2;
        top = (height - FRAME_H) / 2;
        int bottomY = top + BOTTOM_Y;
        hexField = new EditorSkin.Field(font, left + HEX_X, bottomY, HEX_W, FIELD_H, Component.translatable("npc_assembler.editor.color_hex"));
        hexField.setMaxLength(6);
        hexField.setFilter(ColorPickerScreen::isHex);
        hexField.setResponder(this::onHexTyped);
        addRenderableWidget(hexField);
        writeHex();
        addRenderableWidget(new EditorSkin.SkinnedButton("button", left + OK_X, bottomY, OK_W, FIELD_H,
                Component.translatable("npc_assembler.editor.color_ok"), button -> confirm()));
    }

    private static boolean isHex(String text) {
        return text.chars().allMatch(character -> Character.digit(character, 16) >= 0);
    }

    private void onHexTyped(String text) {
        if (writingHex || text.length() != 6) {
            return;
        }
        setFromRgb(Integer.parseInt(text, 16));
    }

    private void writeHex() {
        writingHex = true;
        hexField.setValue(String.format(Locale.ROOT, "%06X", rgb()));
        writingHex = false;
    }

    private void confirm() {
        ColorHistory.add(rgb());
        onPick.accept(rgb());
        onClose();
    }

    private int rgb() {
        return Mth.hsvToRgb(hue, saturation, brightness) & 0xFFFFFF;
    }

    private void setFromRgb(int color) {
        float red = (color >> 16 & 0xFF) / 255F;
        float green = (color >> 8 & 0xFF) / 255F;
        float blue = (color & 0xFF) / 255F;
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float delta = max - min;
        brightness = max;
        saturation = max == 0 ? 0 : delta / max;
        if (delta == 0) {
            return; // grey: keep the hue the bar already shows
        }
        float sixths;
        if (max == red) {
            sixths = (green - blue) / delta;
        } else if (max == green) {
            sixths = 2 + (blue - red) / delta;
        } else {
            sixths = 4 + (red - green) / delta;
        }
        hue = Mth.positiveModulo(sixths / 6F, 1F);
    }

    // Hue at a row of the bar: red at the top, then magenta, blue, cyan, green, yellow, and red at the bottom.
    private static float hueAt(int row) {
        return Mth.positiveModulo(1F - row / (float) (BAR_H - 1), 1F);
    }

    private int hueRow() {
        return Math.round((hue == 0 ? 0 : 1F - hue) * (BAR_H - 1));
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
        // the window behind may itself be a popup drawn in front of the editor: start a fresh depth range over it
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        Theme theme = Theme.get();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        graphics.fill(0, 0, width, height, theme.popupShade);
        graphics.flush();
        GuiUtil.setShadowFloorHere(graphics, 0.5F);
        graphics.pose().translate(0, 0, 1);
        GuiUtil.withShadow(graphics, () -> graphics.blit(FRAME, left, top, 0, 0, FRAME_W, FRAME_H, FRAME_W, FRAME_H));
        graphics.drawString(font, title, left + 5, top + 5, TITLE_COLOR, false);

        drawSquare(graphics);
        drawHueBar(graphics);
        drawSelectors(graphics);
        drawHistory(graphics, mouseX, mouseY);
        drawCompare(graphics);
        graphics.drawString(font, "#", left + HASH_X, top + BOTTOM_Y + 4, TITLE_COLOR, false);

        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.flush();
        graphics.pose().popPose();
    }

    private void drawSquare(GuiGraphics graphics) {
        int x0 = left + SQUARE_X;
        int y0 = top + SQUARE_Y;
        for (int column = 0; column < SQUARE_SIZE; column++) {
            float columnSaturation = column / (float) (SQUARE_SIZE - 1);
            int topColor = 0xFF000000 | Mth.hsvToRgb(hue, columnSaturation, 1F);
            graphics.fillGradient(x0 + column, y0, x0 + column + 1, y0 + SQUARE_SIZE, topColor, 0xFF000000);
        }
    }

    private void drawHueBar(GuiGraphics graphics) {
        int x0 = left + BAR_X;
        int y0 = top + BAR_Y;
        for (int row = 0; row < BAR_H; row++) {
            graphics.fill(x0, y0 + row, x0 + BAR_W, y0 + row + 1, 0xFF000000 | Mth.hsvToRgb(hueAt(row), 1F, 1F));
        }
    }

    private void drawSelectors(GuiGraphics graphics) {
        // round selector on the square, black on light colors and white on dark ones, kept inside the well
        int pointX = left + SQUARE_X + Math.round(saturation * (SQUARE_SIZE - 1));
        int pointY = top + SQUARE_Y + Math.round((1F - brightness) * (SQUARE_SIZE - 1));
        int ringV = isLight(rgb()) ? RING_BLACK_V : RING_WHITE_V;
        // the sprites have half-transparent corners: blit doesn't blend unless asked
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.enableScissor(left + SQUARE_X, top + SQUARE_Y, left + SQUARE_X + SQUARE_SIZE, top + SQUARE_Y + SQUARE_SIZE);
        graphics.blit(SELECTORS, pointX - RING_SIZE / 2, pointY - RING_SIZE / 2, 1, ringV, RING_SIZE, RING_SIZE, SELECTORS_W, SELECTORS_H);
        graphics.disableScissor();

        // arrow right of the hue bar, pointing at it
        int arrowY = top + BAR_Y + hueRow() - ARROW_H / 2;
        graphics.blit(SELECTORS, left + ARROW_X, arrowY, ARROW_U, ARROW_V, ARROW_W, ARROW_H, SELECTORS_W, SELECTORS_H);
        RenderSystem.disableBlend();
    }

    private void drawHistory(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Integer> colors = ColorHistory.colors();
        for (int slot = 0; slot < ColorHistory.SIZE; slot++) {
            int x1 = left + HISTORY_X + slot * HISTORY_PITCH;
            int y1 = top + HISTORY_Y;
            int x2 = x1 + HISTORY_SIZE;
            int y2 = y1 + HISTORY_SIZE;
            graphics.fill(x1, y1, x2, y2, 0xFF000000);
            int fill = slot < colors.size() ? 0xFF000000 | colors.get(slot) : EMPTY_SLOT;
            graphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, fill);
            if (slot < colors.size() && mouseX >= x1 && mouseX < x2 && mouseY >= y1 && mouseY < y2) {
                graphics.renderOutline(x1, y1, HISTORY_SIZE, HISTORY_SIZE, 0xFFFFFFFF);
            }
        }
    }

    private int historySlotAt(double mouseX, double mouseY) {
        double localX = mouseX - left - HISTORY_X;
        double localY = mouseY - top - HISTORY_Y;
        if (localX < 0 || localY < 0 || localY >= HISTORY_SIZE) {
            return -1;
        }
        int slot = (int) (localX / HISTORY_PITCH);
        boolean onSquare = localX - slot * HISTORY_PITCH < HISTORY_SIZE;
        return onSquare && slot < ColorHistory.colors().size() ? slot : -1;
    }

    private void drawCompare(GuiGraphics graphics) {
        int x1 = left + COMPARE_X;
        int y1 = top + BOTTOM_Y;
        int x2 = x1 + COMPARE_W;
        int y2 = y1 + FIELD_H;
        int middle = x1 + COMPARE_W / 2;
        graphics.fill(x1, y1, x2, y2, 0xFF000000);
        graphics.fill(x1 + 1, y1 + 1, middle, y2 - 1, 0xFF000000 | oldColor);
        graphics.fill(middle, y1 + 1, x2 - 1, y2 - 1, 0xFF000000 | rgb());
    }

    private static boolean isLight(int color) {
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;
        return red * 0.299F + green * 0.587F + blue * 0.114F > 127.5F;
    }

    private boolean inSquare(double mouseX, double mouseY) {
        return mouseX >= left + SQUARE_X - 1 && mouseX < left + SQUARE_X + SQUARE_SIZE + 1
                && mouseY >= top + SQUARE_Y - 1 && mouseY < top + SQUARE_Y + SQUARE_SIZE + 1;
    }

    private boolean inHueBar(double mouseX, double mouseY) {
        return mouseX >= left + BAR_X - 1 && mouseX < left + ARROW_X + ARROW_W + 2
                && mouseY >= top + BAR_Y - 2 && mouseY < top + BAR_Y + BAR_H + 2;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && inSquare(mouseX, mouseY)) {
            drag = Drag.SQUARE;
            dragTo(mouseX, mouseY);
            return true;
        }
        if (button == 0 && inHueBar(mouseX, mouseY)) {
            drag = Drag.HUE;
            dragTo(mouseX, mouseY);
            return true;
        }
        int historySlot = historySlotAt(mouseX, mouseY);
        if (button == 0 && historySlot >= 0) {
            setFromRgb(ColorHistory.colors().get(historySlot));
            writeHex();
            return true;
        }
        if (button == 0 && (mouseX < left || mouseX >= left + FRAME_W || mouseY < top || mouseY >= top + FRAME_H)) {
            onClose(); // click outside -> cancel
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (drag != Drag.NONE) {
            dragTo(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (drag != Drag.NONE) {
            drag = Drag.NONE;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void dragTo(double mouseX, double mouseY) {
        if (drag == Drag.SQUARE) {
            saturation = Mth.clamp((float) (mouseX - left - SQUARE_X) / (SQUARE_SIZE - 1), 0F, 1F);
            brightness = 1F - Mth.clamp((float) (mouseY - top - SQUARE_Y) / (SQUARE_SIZE - 1), 0F, 1F);
        } else if (drag == Drag.HUE) {
            int row = Mth.clamp((int) Math.round(mouseY - top - BAR_Y), 0, BAR_H - 1);
            hue = hueAt(row);
        }
        writeHex();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Enter in the hex box confirms, like the Ok button
        if (hexField.isFocused() && (keyCode == 257 || keyCode == 335)) {
            confirm();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
        if (parent instanceof EditorScreen editor) {
            editor.rebuildInspector();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
