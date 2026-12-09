package net.to0pa.npc_assembler.client.mixin;

import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import net.minecraft.client.renderer.GameRenderer;
import net.to0pa.npc_assembler.client.impl.editor.PositionPicker;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// While choosing a walk position in the editor, the crosshair targets blocks far away (see PositionPicker).
@ApiStatus.Internal
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "pick(F)V", at = @At("TAIL"))
    private void npc_assembler$pickFarForPositionPicker(float partialTicks, CallbackInfo ci) {
        PositionPicker.overridePick(partialTicks);
    }
}
