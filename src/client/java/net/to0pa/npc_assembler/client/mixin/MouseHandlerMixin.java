package net.to0pa.npc_assembler.client.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import net.to0pa.npc_assembler.client.ClientHooks;
import net.to0pa.npc_assembler.client.impl.editor.PositionPicker;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ApiStatus.Internal
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    // While the dialog eats the wheel, vanilla's whole scroll branch is skipped by making the player read null.
    @Definition(id = "minecraft", field = "Lnet/minecraft/client/MouseHandler;minecraft:Lnet/minecraft/client/Minecraft;")
    @Definition(id = "player", field = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/client/player/LocalPlayer;")
    @Expression("this.minecraft.player")
    @ModifyExpressionValue(method = "onScroll", at = @At("MIXINEXTRAS:EXPRESSION"))
    private LocalPlayer npc_assembler$scrollAnswers(LocalPlayer player, long window, double xOffset, double yOffset) {
        return ClientHooks.onScroll(yOffset) ? null : player;
    }

    // While choosing a position in the editor, the mouse turns the picker's camera instead of the player.
    @Definition(id = "minecraft", field = "Lnet/minecraft/client/MouseHandler;minecraft:Lnet/minecraft/client/Minecraft;")
    @Definition(id = "player", field = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/client/player/LocalPlayer;")
    @Definition(id = "turn", method = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V")
    @Expression("this.minecraft.player.turn(?, ?)")
    @WrapWithCondition(method = "turnPlayer", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean npc_assembler$turnPickerCamera(LocalPlayer player, double yRot, double xRot) {
        return !PositionPicker.turnCamera(yRot, xRot);
    }

    @Inject(method = "turnPlayer", at = @At("RETURN"))
    private void npc_assembler$lockCamera(CallbackInfo ci) {
        ClientHooks.lockCamera();
    }
}
