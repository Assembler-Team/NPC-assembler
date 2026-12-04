package net.to0pa.npc_assembler.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.to0pa.npc_assembler.api.NpcProgram;
import net.to0pa.npc_assembler.impl.npc.NpcHolder;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@ApiStatus.Internal
@Mixin(Entity.class)
public abstract class EntityMixin {
    @ModifyReturnValue(method = "isInvulnerableTo", at = @At("RETURN"))
    private boolean npc_assembler$invulnerable(boolean original, DamageSource source) {
        Optional<NpcProgram> program = NpcHolder.get((Entity) (Object) this);
        if (program.isPresent() && program.get().info.invulnerable
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }
        return original;
    }
}
