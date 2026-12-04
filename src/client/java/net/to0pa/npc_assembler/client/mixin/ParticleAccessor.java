package net.to0pa.npc_assembler.client.mixin;

import dev.kikugie.fletching_table.mixin.MixinEnvironment;
import net.minecraft.client.particle.Particle;
import org.jetbrains.annotations.ApiStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@ApiStatus.Internal
@MixinEnvironment(type = MixinEnvironment.Env.CLIENT)
@Mixin(Particle.class)
public interface ParticleAccessor {
    @Accessor("gravity")
    void npc_assembler$setGravity(float gravity);
}
