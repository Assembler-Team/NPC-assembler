package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import net.to0pa.npc_assembler.impl.theme.Theme;
import org.jetbrains.annotations.ApiStatus;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

// A message box over a dark layer. Any button (or Esc) closes it and runs its action.
@ApiStatus.Internal
public final class Popup {
    private static final int WIDTH = 220;
    private static final int PAD = 8;
    private static final int BUTTON_H = 16;
    private static final int BUTTON_GAP = 4;
    private static final int LINE_H = 10;

    private record Option(Component label, boolean danger, Runnable action) {
    }

    private final Component message;
    private final List<Option> options = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();
    private List<FormattedCharSequence> lines = List.of();
    private int x;
    private int y;
    private int height;
    private Runnable onClose = () -> {
    };

    private Popup(Component message) {
        this.message = message;
    }

    public static Popup of(Component message) {
        return new Popup(message);
    }

    public Popup button(Component label, Runnable action) {
        options.add(new Option(label, false, action));
        return this;
    }

    public Popup danger(Component label, Runnable action) {
        options.add(new Option(label, true, action));
        return this;
    }

    void onClose(Runnable onClose) {
        this.onClose = onClose;
    }

    void layout(Font font, int screenW, int screenH) {
        lines = font.split(message, WIDTH - PAD * 2);
        height = PAD + lines.size() * LINE_H + PAD + BUTTON_H + PAD;
        x = (screenW - WIDTH) / 2;
        y = (screenH - height) / 2;
        buttons.clear();
        int count = Math.max(1, options.size());
        int bw = (WIDTH - PAD * 2 - BUTTON_GAP * (count - 1)) / count;
        int by = y + height - PAD - BUTTON_H;
        for (int i = 0; i < options.size(); i++) {
            Option option = options.get(i);
            int bx = x + PAD + i * (bw + BUTTON_GAP);
            Button.OnPress press = value -> choose(option);
            String texture = option.danger() ? "button_danger" : "button";
            buttons.add(new EditorSkin.SkinnedButton(texture, bx, by, bw, BUTTON_H, option.label(), press));
        }
    }

    private void choose(Option option) {
        onClose.run();
        if (option.action() != null) {
            option.action().run();
        }
    }

    void render(GuiGraphics graphics, Font font, int screenW, int screenH, int mouseX, int mouseY, float partialTick) {
        Theme theme = Theme.get();
        graphics.fill(0, 0, screenW, screenH, theme.popupShade);
        graphics.flush(); // the layer must be drawn before the box, not batched after it
        GuiUtil.setShadowFloorHere(graphics, 1.0F); // shadows show on the dark layer only
        graphics.pose().translate(0, 0, 50);
        GuiUtil.slicedShadowed(graphics, EditorSkin.MENU, x, y, WIDTH, height);
        int ty = y + PAD;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, x + (WIDTH - font.width(line)) / 2, ty, theme.popupText, false);
            ty += LINE_H;
        }
        for (Button b : buttons) {
            b.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Button b : buttons) {
            if (b.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        return true; // clicks outside do nothing, but never reach the screen under it
    }

    boolean keyPressed(int keyCode) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && !options.isEmpty()) {
            choose(options.get(options.size() - 1));
        }
        return true;
    }
}
