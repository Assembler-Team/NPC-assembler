package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import net.to0pa.npc_assembler.client.mixin.ParticleEngineAccessor;
import net.to0pa.npc_assembler.impl.theme.Theme;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

// Picks a particle from animated previews with search. Only particles without extra options are listed.
@ApiStatus.Internal
public final class ParticlePickerScreen extends PickerScreen<ResourceLocation> {
    private static final int CELL = 22;
    private static final int COLS = 12;
    private static final int PAD = 8;
    private static final int SCROLL_W = 6;

    private final List<ResourceLocation> all = new ArrayList<>();
    private List<ResourceLocation> shown = List.of();
    private int scrollRow;
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int gridX;
    private int gridY;
    private int rows;
    private EditBox search;

    public ParticlePickerScreen(EditorScreen parent, Consumer<ResourceLocation> onPick) {
        super(parent, onPick, Component.translatable("npc_assembler.particle_picker.title"));
    }

    static void drawParticle(GuiGraphics graphics, String id, int x, int y, int size) {
        ResourceLocation key = id == null ? null : ResourceLocation.tryParse(id.trim().toLowerCase(Locale.ROOT));
        SpriteSet set = null;
        if (key != null) {
            ParticleEngine particleEngine = Minecraft.getInstance().particleEngine;
            set = ((ParticleEngineAccessor) particleEngine).npc_assembler$spriteSets().get(key);
        }
        TextureAtlasSprite sprite = null;
        if (set != null) {
            try {
                int frame = (int) (Util.getMillis() / 150 % 8);
                sprite = set.get(frame, 7);
            } catch (RuntimeException e) {
                sprite = null; // empty sprite set
            }
        }
        if (sprite == null) {
            var font = Minecraft.getInstance().font;
            graphics.drawString(font, "?", x + (size - font.width("?")) / 2, y + (size - 8) / 2, Theme.get().panelText, false);
            return;
        }
        graphics.blit(x, y, 0, size, size, sprite);
    }

    @Override
    protected void init() {
        parent.init(minecraft, width, height); // the editor stays drawn behind the picker
        if (all.isEmpty()) {
            for (ResourceLocation key : BuiltInRegistries.PARTICLE_TYPE.keySet()) {
                if (BuiltInRegistries.PARTICLE_TYPE.get(key) instanceof SimpleParticleType) {
                    all.add(key);
                }
            }
            all.sort(Comparator.comparing(Object::toString));
        }
        panelW = PAD * 2 + COLS * CELL + SCROLL_W;
        int fixed = PAD + 12 + 16 + 6 + 6 + 18 + PAD;
        rows = Mth.clamp((height - 20 - fixed) / CELL, 3, 8);
        panelH = fixed + rows * CELL;
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        int searchY = top + PAD + 12;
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
        addRenderableWidget(new EditorSkin.SkinnedButton("button", left + panelW - PAD - 56, gridY + rows * CELL + 6, 56, 18, Component.translatable("gui.cancel"), value -> onClose()));
        refresh();
    }

    private void refresh() {
        String query = search.getValue().toLowerCase(Locale.ROOT).trim();
        List<ResourceLocation> result = new ArrayList<>();
        for (ResourceLocation id : all) {
            if (query.isEmpty() || id.toString().contains(query)) {
                result.add(id);
            }
        }
        shown = result;
        scrollRow = Math.min(scrollRow, maxScroll());
    }

    private int maxScroll() {
        return Math.max(0, (shown.size() + COLS - 1) / COLS - rows);
    }

    private int cellAt(double mx, double my) {
        if (mx < gridX || mx >= gridX + COLS * CELL || my < gridY || my >= gridY + rows * CELL) {
            return -1;
        }
        int index = ((int) (my - gridY) / CELL + scrollRow) * COLS + (int) (mx - gridX) / CELL;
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

        int hovered = cellAt(mouseX, mouseY);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < COLS; col++) {
                int cx = gridX + col * CELL;
                int cy = gridY + row * CELL;
                graphics.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, 0xFF373737);
                int index = (row + scrollRow) * COLS + col;
                if (index < shown.size()) {
                    drawParticle(graphics, shown.get(index).toString(), cx + 3, cy + 3, CELL - 6);
                }
                if (index == hovered) {
                    graphics.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, 0x60FFFFFF);
                }
            }
        }
        if (shown.isEmpty()) {
            graphics.drawString(font, Component.translatable("npc_assembler.particle_picker.nothing"), gridX + 4, gridY + 7, theme.panelText, false);
        }
        int max = maxScroll();
        if (max > 0) {
            int trackX = gridX + COLS * CELL + 2;
            int trackH = rows * CELL;
            graphics.fill(trackX, gridY, trackX + 4, gridY + trackH, 0x40000000);
            int barH = Math.max(10, trackH * rows / (rows + max));
            int barY = gridY + (trackH - barH) * scrollRow / max;
            graphics.fill(trackX, barY, trackX + 4, barY + barH, (theme.panelText & 0xFFFFFF) | 0xE0000000);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (hovered >= 0) {
            graphics.renderTooltip(font, Component.literal(label(shown.get(hovered))), mouseX, mouseY);
        }
        graphics.flush();
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int index = cellAt(mx, my);
        if (index >= 0) {
            pick(shown.get(index));
            return true;
        }
        int trackX = gridX + COLS * CELL + 2;
        if (maxScroll() > 0 && mx >= trackX && mx < trackX + 4 && my >= gridY && my < gridY + rows * CELL) {
            scrollRow = (int) Math.round((my - gridY) / (rows * CELL) * maxScroll());
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected boolean scroll(double amount) {
        scrollRow = Mth.clamp(scrollRow - (int) Math.signum(amount), 0, maxScroll());
        return true;
    }
}
