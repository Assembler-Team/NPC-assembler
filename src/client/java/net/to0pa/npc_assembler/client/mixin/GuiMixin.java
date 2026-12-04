package net.to0pa.npc_assembler.client.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.to0pa.npc_assembler.client.impl.WandModeBar;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The held-item name popup above the hotbar overlaps the wand's mode bar, so it is skipped while the bar is shown.
@ApiStatus.Internal
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Definition(id = "renderSelectedItemName", method = "Lnet/minecraft/client/gui/Gui;renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;)V")
    @Expression("this.renderSelectedItemName(?)")
    @WrapWithCondition(method = "renderHotbarAndDecorations", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean npc_assembler$hideItemNameBehindWandModeBar(Gui instance, GuiGraphics guiGraphics) {
        return !WandModeBar.isOpen(Minecraft.getInstance());
    }
}
