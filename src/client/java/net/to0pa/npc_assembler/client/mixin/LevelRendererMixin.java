package net.to0pa.npc_assembler.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.to0pa.npc_assembler.client.impl.editor.PositionPicker;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// While choosing a walk position in the editor, the block outline is a blue rectangle on the block's top face.
@ApiStatus.Internal
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = "renderHitOutline", at = @At("HEAD"), cancellable = true)
    private void npc_assembler$positionPickerOutline(PoseStack poseStack, VertexConsumer consumer, Entity entity,
                                                     double camX, double camY, double camZ, BlockPos pos, BlockState state,
                                                     CallbackInfo ci) {
        if (PositionPicker.isActive()) {
            PositionPicker.renderOutline(poseStack, consumer, camX, camY, camZ, pos, state);
            ci.cancel();
        }
    }
}
