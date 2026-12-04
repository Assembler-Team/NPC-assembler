package net.to0pa.npc_assembler.client.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import net.minecraft.client.gui.components.ChatComponent;
import net.to0pa.npc_assembler.client.impl.dialog.ClientDialog;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Hides chat while in a dialog.
@ApiStatus.Internal
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(ChatComponent.class)
public class ChatComponentMixin {
    @Definition(id = "isChatHidden", method = "Lnet/minecraft/client/gui/components/ChatComponent;isChatHidden()Z")
    @Expression("this.isChatHidden() == false")
    @ModifyExpressionValue(method = "render", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean npc_assembler$hideChat(boolean original) {
        return original && !ClientDialog.isActive();
    }
}
