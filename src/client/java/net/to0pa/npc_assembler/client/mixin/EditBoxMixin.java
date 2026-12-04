package net.to0pa.npc_assembler.client.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.sugar.Local;
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.to0pa.npc_assembler.client.impl.editor.EditorSkin;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if neoforge {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
*///?} else {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
//?}

// One-line text boxes draw without a shadow while an editor window is open (per-loader overloads wrapped below).
@ApiStatus.Internal
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(EditBox.class)
public abstract class EditBoxMixin {
    //? if neoforge {
    /*@Definition(id = "guiGraphics", local = @Local(type = GuiGraphics.class, argsOnly = true))
    @Definition(id = "drawString", method = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I")
    @Expression("guiGraphics.drawString(?, ?, ?, ?, ?, @(?))")
    @ModifyExpressionValue(method = "renderWidget", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean npc_assembler$noShadowFlagged(boolean shadow) {
        return shadow && !EditorSkin.active();
    }

    @Definition(id = "guiGraphics", local = @Local(type = GuiGraphics.class, argsOnly = true))
    @Definition(id = "drawString", method = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I")
    @Expression("guiGraphics.drawString(?, ?, ?, ?, ?, @(?))")
    @ModifyExpressionValue(method = "renderWidget", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean npc_assembler$noShadowHintFlagged(boolean shadow) {
        return shadow && !EditorSkin.active();
    }

    @Definition(id = "guiGraphics", local = @Local(type = GuiGraphics.class, argsOnly = true))
    @Definition(id = "drawString", method = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I")
    @Expression("guiGraphics.drawString(?, ?, ?, ?, ?, @(?))")
    @ModifyExpressionValue(method = "renderWidget", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean npc_assembler$noShadowCursorFlagged(boolean shadow) {
        return shadow && !EditorSkin.active();
    }
    *///?} else {
    @Definition(id = "guiGraphics", local = @Local(type = GuiGraphics.class, argsOnly = true))
    @Definition(id = "drawString", method = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I")
    @Expression("guiGraphics.drawString(?, ?, ?, ?, ?)")
    @WrapOperation(method = "renderWidget", at = @At("MIXINEXTRAS:EXPRESSION"))
    private int npc_assembler$noShadowCursor(GuiGraphics guiGraphics, Font font, FormattedCharSequence text, int x, int y, int color, Operation<Integer> original) {
        if (EditorSkin.active()) {
            return guiGraphics.drawString(font, text, x, y, color, false);
        }
        return original.call(guiGraphics, font, text, x, y, color);
    }

    @Definition(id = "guiGraphics", local = @Local(type = GuiGraphics.class, argsOnly = true))
    @Definition(id = "drawString", method = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I")
    @Expression("guiGraphics.drawString(?, ?, ?, ?, ?)")
    @WrapOperation(method = "renderWidget", at = @At("MIXINEXTRAS:EXPRESSION"))
    private int npc_assembler$noShadow(GuiGraphics graphics, Font font, String text, int x, int y, int color, Operation<Integer> original) {
        if (EditorSkin.active()) {
            return graphics.drawString(font, text, x, y, color, false);
        }
        return original.call(graphics, font, text, x, y, color);
    }

    @Definition(id = "guiGraphics", local = @Local(type = GuiGraphics.class, argsOnly = true))
    @Definition(id = "drawString", method = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I")
    @Expression("guiGraphics.drawString(?, ?, ?, ?, ?)")
    @WrapOperation(method = "renderWidget", at = @At("MIXINEXTRAS:EXPRESSION"))
    private int npc_assembler$noShadowHint(GuiGraphics graphics, Font font, Component text, int x, int y, int color, Operation<Integer> original) {
        if (EditorSkin.active()) {
            return graphics.drawString(font, text, x, y, color, false);
        }
        return original.call(graphics, font, text, x, y, color);
    }
    //?}
}
