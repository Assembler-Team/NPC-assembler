package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import net.to0pa.npc_assembler.impl.theme.Theme;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

@ApiStatus.Internal
public final class SoundPickerScreen extends PickerScreen<ResourceLocation> {
    private static final int PAD = 8;
    private static final int ROW = 14;
    private static final int LIST_W = 260;
    private static final int SCROLL_W = 6;
    private static final int PLAY_W = 14;

    private final List<ResourceLocation> all = new ArrayList<>();
    private List<ResourceLocation> shown = List.of();
    private int scroll;
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int listX;
    private int listY;
    private int rows;
    private EditBox search;

    public SoundPickerScreen(EditorScreen parent, Consumer<ResourceLocation> onPick) {
        super(parent, onPick, Component.translatable("npc_assembler.sound_picker.title"));
    }

    static void preview(String sound, float volume, float pitch) {
        ResourceLocation key = sound == null ? null : ResourceLocation.tryParse(sound.trim().toLowerCase(Locale.ROOT));
        if (key == null) {
            return;
        }
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(key), pitch, Math.min(1.0F, volume)));
    }

    @Override
    protected void init() {
        parent.init(minecraft, width, height); // the editor stays drawn behind the picker
        if (all.isEmpty()) {
            all.addAll(minecraft.getSoundManager().getAvailableSounds());
            all.sort(Comparator.comparing(Object::toString));
        }
        panelW = PAD * 2 + LIST_W + SCROLL_W;
        int fixed = PAD + 12 + 16 + 6 + 6 + 18 + PAD;
        rows = Mth.clamp((height - 20 - fixed) / ROW, 4, 16);
        panelH = fixed + rows * ROW;
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        int searchY = top + PAD + 12;
        listX = left + PAD;
        listY = searchY + 16 + 6;

        String query = search == null ? "" : search.getValue();
        search = new EditorSkin.Field(font, left + PAD, searchY, panelW - PAD * 2, 16,
                Component.translatable("npc_assembler.picker.search"));
        search.setMaxLength(80);
        search.setValue(query);
        search.setHint(Component.translatable("npc_assembler.picker.search").withStyle(ChatFormatting.GRAY));
        search.setResponder(value -> refresh());
        addRenderableWidget(search);
        setInitialFocus(search);
        addRenderableWidget(new EditorSkin.SkinnedButton("button", left + panelW - PAD - 56, listY + rows * ROW + 6, 56, 18, Component.translatable("gui.cancel"), value -> onClose()));
        refresh();
    }

    private void refresh() {
        String[] words = search.getValue().toLowerCase(Locale.ROOT).trim().split("\\s+");
        List<ResourceLocation> result = new ArrayList<>();
        for (ResourceLocation id : all) {
            String text = id.toString();
            boolean match = true;
            for (String word : words) {
                if (!word.isEmpty() && !text.contains(word)) {
                    match = false;
                    break;
                }
            }
            if (match) {
                result.add(id);
            }
        }
        shown = result;
        scroll = Math.min(scroll, maxScroll());
    }

    private int maxScroll() {
        return Math.max(0, shown.size() - rows);
    }

    private int rowAt(double mx, double my) {
        if (mx < listX || mx >= listX + LIST_W || my < listY || my >= listY + rows * ROW) {
            return -1;
        }
        int index = (int) ((my - listY) / ROW) + scroll;
        return index < shown.size() ? index : -1;
    }

    private static String label(ResourceLocation id) {
        return id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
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
        Component count = Component.literal(Integer.toString(shown.size()));
        graphics.drawString(font, count, left + panelW - PAD - font.width(count), top + PAD, theme.panelText, false);

        graphics.fill(listX, listY, listX + LIST_W, listY + rows * ROW, 0x30000000);
        int hovered = rowAt(mouseX, mouseY);
        for (int row = 0; row < rows && row + scroll < shown.size(); row++) {
            int index = row + scroll;
            int ry = listY + row * ROW;
            boolean onPlay = index == hovered && mouseX < listX + PLAY_W;
            if (index == hovered) {
                graphics.fill(onPlay ? listX : listX + PLAY_W, ry, onPlay ? listX + PLAY_W : listX + LIST_W, ry + ROW, 0x50FFFFFF);
            }
            int px = listX + 4;
            int py = ry + 3;
            for (int i = 0; i < 4; i++) {
                graphics.fill(px + i, py + i, px + i + 1, py + 8 - i, theme.panelText | 0xFF000000);
            }
            graphics.drawString(font, font.plainSubstrByWidth(label(shown.get(index)), LIST_W - PLAY_W - 4),
                    listX + PLAY_W + 2, ry + 3, theme.panelText, false);
        }
        if (shown.isEmpty()) {
            graphics.drawString(font, Component.translatable("npc_assembler.sound_picker.nothing"), listX + 4, listY + 4, theme.panelText, false);
        }
        int max = maxScroll();
        if (max > 0) {
            int trackX = listX + LIST_W + 2;
            int trackH = rows * ROW;
            graphics.fill(trackX, listY, trackX + 4, listY + trackH, 0x40000000);
            int barH = Math.max(10, trackH * rows / (rows + max));
            int barY = listY + (trackH - barH) * scroll / max;
            graphics.fill(trackX, barY, trackX + 4, barY + barH, (theme.panelText & 0xFFFFFF) | 0xE0000000);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (hovered >= 0 && mouseX < listX + PLAY_W) {
            graphics.renderTooltip(font, Component.translatable("npc_assembler.sound_picker.play"), mouseX, mouseY);
        }
        graphics.flush();
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int index = rowAt(mx, my);
        if (index >= 0) {
            if (mx < listX + PLAY_W) {
                preview(shown.get(index).toString(), 1.0F, 1.0F);
            } else {
                pick(shown.get(index));
            }
            return true;
        }
        int trackX = listX + LIST_W + 2;
        if (maxScroll() > 0 && mx >= trackX && mx < trackX + 4 && my >= listY && my < listY + rows * ROW) {
            scroll = (int) Math.round((my - listY) / (rows * ROW) * maxScroll());
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected boolean scroll(double amount) {
        scroll = Mth.clamp(scroll - (int) Math.signum(amount) * 3, 0, maxScroll());
        return true;
    }
}
