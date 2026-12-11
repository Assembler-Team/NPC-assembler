package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.client.impl.GuiUtil;
import org.jetbrains.annotations.ApiStatus;

// The coin at the right of a setting in the settings panel: turns the setting external (yellow coin)
// or back (dark coin). See BlockPanel#external.
@ApiStatus.Internal
final class ExternalButton extends Button {
    static final int WIDTH = 10;
    static final int HEIGHT = 9;
    // room a setting's widget leaves for the coin
    static final int SPACE = WIDTH + 4;
    private static final ResourceLocation ON = NpcAssembler.id("textures/gui/editor/ui/external_on.png");
    private static final ResourceLocation OFF = NpcAssembler.id("textures/gui/editor/ui/external_off.png");

    private final boolean external;

    ExternalButton(int x, int y, boolean external, OnPress onPress) {
        super(x, y, WIDTH, HEIGHT, Component.translatable(external ? "npc_assembler.editor.external_on" : "npc_assembler.editor.external_off"),
                onPress, DEFAULT_NARRATION);
        this.external = external;
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        ResourceLocation tex = external ? ON : OFF;
        GuiUtil.withShadow(graphics, () -> graphics.blit(tex, getX(), getY(), 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT));
    }
}
