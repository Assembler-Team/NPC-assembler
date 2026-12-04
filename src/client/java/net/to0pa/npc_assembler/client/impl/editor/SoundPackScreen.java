package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import net.to0pa.npc_assembler.client.impl.Slice;
import net.to0pa.npc_assembler.client.impl.SoundPackAudio;
import net.to0pa.npc_assembler.impl.block.NpcInfo;
import net.to0pa.npc_assembler.impl.server.SoundPacks;
import net.to0pa.npc_assembler.impl.theme.Theme;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@ApiStatus.Internal
public final class SoundPackScreen extends PickerScreen<String> {
    private static final int PAD = 8;
    private static final int CARD_W = 76;
    private static final int CARD_H = 96;
    private static final int GAP = 6;
    private static final int ART = 64;
    private static final int PLAY = 16;
    private static final int PREVIEW_LETTERS = 28;

    private final NpcInfo info;
    private final String current;
    private final float typingSpeed;
    private List<SoundPacks.SoundPack> packs = List.of();
    private int cols;
    private int viewH;
    private double scroll;
    private double targetScroll;
    private boolean draggingBar;
    private long lastFrame;
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int gridX;
    private int gridY;
    private SoundPacks.SoundPack previewing;
    private float previewShown;

    public SoundPackScreen(EditorScreen parent, NpcInfo info, Consumer<String> onPick) {
        super(parent, onPick, Component.translatable("npc_assembler.sound_pack_picker.title"));
        this.info = info;
        this.current = info.soundPack;
        this.typingSpeed = info.typingSpeed;
    }

    @Override
    protected void init() {
        parent.init(minecraft, width, height); // the editor stays drawn behind the picker
        packs = new ArrayList<>(SoundPacks.all());
        packs.add(SoundPacks.custom(info));
        cols = Mth.clamp((width - 40 - PAD * 2 + GAP) / (CARD_W + GAP), 1, 5);
        int fixed = PAD + 12 + 4 + 6 + 18 + PAD;
        int needed = (packs.size() + cols - 1) / cols;
        int contentH = needed * (CARD_H + GAP) - GAP;
        // as tall as the cards, or the screen: then part of a row shows, so it is clear it scrolls
        viewH = Mth.clamp(height - 20 - fixed, CARD_H / 2, contentH);
        panelW = PAD * 2 + cols * CARD_W + (cols - 1) * GAP + 8;
        panelH = fixed + viewH;
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        gridX = left + PAD;
        gridY = top + PAD + 12 + 4;
        targetScroll = Math.min(targetScroll, maxScroll());
        scroll = Math.min(scroll, maxScroll());
        addRenderableWidget(new EditorSkin.SkinnedButton("button", left + panelW - PAD - 56, top + panelH - PAD - 18, 56, 18, Component.translatable("gui.cancel"), value -> onClose()));
    }

    private int maxScroll() {
        int contentH = (packs.size() + cols - 1) / cols * (CARD_H + GAP) - GAP;
        return Math.max(0, contentH - viewH);
    }

    private int cardAt(double mx, double my) {
        if (mx < gridX || my < gridY || my >= gridY + viewH) {
            return -1;
        }
        double inY = my - gridY + scroll;
        int col = (int) ((mx - gridX) / (CARD_W + GAP));
        int row = (int) (inY / (CARD_H + GAP));
        if (col >= cols || mx - gridX - col * (CARD_W + GAP) >= CARD_W || inY - row * (CARD_H + GAP) >= CARD_H) {
            return -1;
        }
        int index = row * cols + col;
        return index < packs.size() ? index : -1;
    }

    private int cardX(int index) {
        return gridX + (index % cols) * (CARD_W + GAP);
    }

    private int cardY(int index) {
        return gridY + (index / cols) * (CARD_H + GAP) - (int) Math.round(scroll);
    }

    private boolean onPlay(int index, double mx, double my) {
        int px = cardX(index) + (CARD_W - ART) / 2 + ART - PLAY - 2;
        int py = cardY(index) + 6 + 3;
        return mx >= px && mx < px + PLAY && my >= py && my < py + PLAY;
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
        GuiUtil.setShadowFloorHere(graphics, 0.5F);
        graphics.pose().translate(0, 0, 1);
        GuiUtil.slicedShadowed(graphics, EditorSkin.PANEL, left, top, panelW, panelH);
        graphics.drawString(font, title.copy().withStyle(ChatFormatting.BOLD), left + PAD, top + PAD, theme.panelText, false);

        long now = System.nanoTime();
        double seconds = lastFrame == 0 ? 0 : Math.min(0.1, (now - lastFrame) / 1.0E9);
        lastFrame = now;
        scroll += (targetScroll - scroll) * (1 - Math.exp(-seconds * 18));
        if (Math.abs(targetScroll - scroll) < 0.5) {
            scroll = targetScroll;
        }
        int hovered = cardAt(mouseX, mouseY);
        int gridW = cols * (CARD_W + GAP) - GAP;
        graphics.enableScissor(gridX - 2, gridY, gridX + gridW + 2, gridY + viewH);
        for (int index = 0; index < packs.size(); index++) {
            int y = cardY(index);
            if (y + CARD_H > gridY && y < gridY + viewH) {
                drawCard(graphics, theme, index, index == hovered, mouseX, mouseY);
            }
        }
        graphics.disableScissor();
        int max = maxScroll();
        if (max > 0) {
            int trackX = barX();
            graphics.fill(trackX, gridY, trackX + 4, gridY + viewH, 0x40000000);
            int barH = barHeight();
            int barY = gridY + (int) Math.round((viewH - barH) * scroll / max);
            graphics.fill(trackX, barY, trackX + 4, barY + barH, (theme.panelText & 0xFFFFFF) | 0xE0000000);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (hovered >= 0 && onPlay(hovered, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("npc_assembler.sound_pack_picker.preview"), mouseX, mouseY);
        }
        graphics.flush();
        graphics.pose().popPose();
    }

    private void drawCard(GuiGraphics graphics, Theme theme, int index, boolean hovered, int mouseX, int mouseY) {
        SoundPacks.SoundPack pack = packs.get(index);
        int x = cardX(index);
        int y = cardY(index);
        boolean selected = id(pack).equals(current);
        GuiUtil.slicedShadowed(graphics, selected ? EditorSkin.PANEL_SELECTED : hovered ? EditorSkin.PANEL_HOVER : EditorSkin.PANEL_BLUE,
                x, y, CARD_W, CARD_H);
        int ax = x + (CARD_W - ART) / 2;
        int ay = y + 6;
        graphics.fill(ax, ay, ax + ART, ay + ART, 0x40000000);
        graphics.flush();
        graphics.pose().pushPose();
        float scale = 3.0F;
        graphics.pose().translate(ax + (ART - 16 * scale) / 2, ay + (ART - 16 * scale) / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.renderItem(pack.icon(), 0, 0);
        graphics.pose().popPose();
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        int px = ax + ART - PLAY - 3;
        int py = ay + 3;
        boolean playHover = hovered && onPlay(index, mouseX, mouseY);
        boolean playing = previewing == pack;
        ResourceLocation icon = playHover || playing ? EditorSkin.ICON_PLAY_HOVER : EditorSkin.ICON_PLAY;
        Slice size = Slice.of(icon);
        GuiUtil.withShadow(graphics, () -> graphics.blit(icon, px, py, PLAY, PLAY, 0, 0, size.width, size.height, size.width, size.height));
        graphics.pose().popPose();
        int ty = ay + ART + 4;
        for (FormattedCharSequence line : font.split(pack.name(), CARD_W - 4).stream().limit(2).toList()) {
            graphics.drawString(font, line, x + (CARD_W - font.width(line)) / 2, ty, 0xFFFFFFFF, true);
            ty += 10;
        }
    }

    private static String id(SoundPacks.SoundPack pack) {
        String id = pack.id().toString();
        return id.equals("npc_assembler:" + SoundPacks.CUSTOM) ? SoundPacks.CUSTOM : id;
    }

    void preview(SoundPacks.SoundPack pack) {
        previewing = pack;
        previewShown = 0;
        SoundPackAudio.typed(pack, -1, 0);
    }

    @Override
    public void tick() {
        if (previewing != null) {
            int before = (int) previewShown;
            previewShown += typingSpeed;
            int after = (int) previewShown;
            if (after >= PREVIEW_LETTERS) {
                previewing = null;
            } else {
                SoundPackAudio.typed(previewing, before, after);
            }
        }
    }

    private int barX() {
        return gridX + cols * (CARD_W + GAP) - GAP + 3;
    }

    private int barHeight() {
        int contentH = viewH + maxScroll();
        return Math.max(12, viewH * viewH / contentH);
    }

    private boolean onBar(double mx, double my) {
        return maxScroll() > 0 && mx >= barX() - 2 && mx < barX() + 6 && my >= gridY && my < gridY + viewH;
    }

    private void dragBar(double my) {
        int barH = barHeight();
        double scrollFraction = (my - gridY - barH / 2.0) / Math.max(1, viewH - barH);
        targetScroll = Mth.clamp(scrollFraction * maxScroll(), 0, maxScroll());
        scroll = targetScroll;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggingBar) {
            dragBar(my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        draggingBar = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (onBar(mx, my)) {
            draggingBar = true;
            dragBar(my);
            return true;
        }
        int index = cardAt(mx, my);
        if (index >= 0) {
            if (onPlay(index, mx, my)) {
                preview(packs.get(index));
            } else {
                pick(id(packs.get(index)));
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected boolean scroll(double amount) {
        targetScroll = Mth.clamp(targetScroll - Math.signum(amount) * (CARD_H + GAP) / 2.0, 0, maxScroll());
        return true;
    }
}
