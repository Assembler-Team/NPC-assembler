package net.to0pa.npc_assembler.client.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.to0pa.npc_assembler.impl.theme.Theme;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The editor's multi-line text boxes draw in the theme's fieldText color, without a shadow in editor windows.
@ApiStatus.Internal
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(MultiLineEditBox.class)
public abstract class MultiLineEditBoxMixin {
    @Definition(id = "guiGraphics", local = @Local(type = GuiGraphics.class, argsOnly = true))
    @Definition(id = "drawString", method = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I")
    @Expression("guiGraphics.drawString(?, ?, ?, ?, @(-2039584))")
    @ModifyExpressionValue(method = "renderContents", require = 0, at = @At("MIXINEXTRAS:EXPRESSION"))
    private int npc_assembler$textStyle(int original) {
        return Theme.get().fieldText;
    }
}
