package net.to0pa.npc_assembler.client.impl;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.to0pa.npc_assembler.NpcAssembler;
import org.jetbrains.annotations.ApiStatus;

/**
 * Full screen textures, drawn like vanilla's screen effects (powder snow outline, carved pumpkin blur).
 */
@ApiStatus.Internal
public final class ScreenOverlays {
    /** Shown while choosing a position for the editor. */
    public static final ResourceLocation POSITION_PICKER = NpcAssembler.id("textures/misc/position_picker_outline.png");
    /** Shown while testing a chat from the editor. */
    public static final ResourceLocation TEST = NpcAssembler.id("textures/misc/test_outline.png");

    private ScreenOverlays() {}

    // Same as Gui.renderTextureOverlay: the whole texture stretched over the screen, behind the rest of the HUD.
    public static void render(GuiGraphics graphics, ResourceLocation texture) {
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(texture, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
