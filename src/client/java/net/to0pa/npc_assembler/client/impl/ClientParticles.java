package net.to0pa.npc_assembler.client.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.to0pa.npc_assembler.client.mixin.ParticleAccessor;
import org.jetbrains.annotations.ApiStatus;

import java.util.Locale;
import java.util.Optional;

@ApiStatus.Internal
public final class ClientParticles {
    private ClientParticles() {}

    public static Optional<ParticleOptions> options(ResourceLocation key) {
        if (key == null || !BuiltInRegistries.PARTICLE_TYPE.containsKey(key)) {
            return Optional.empty();
        }
        return BuiltInRegistries.PARTICLE_TYPE.get(key) instanceof SimpleParticleType simple ? Optional.of(simple) : Optional.empty();
    }

    public static Optional<ParticleOptions> options(String id) {
        return options(id == null ? null : ResourceLocation.tryParse(id.trim().toLowerCase(Locale.ROOT)));
    }

    public static void spawn(ResourceLocation id, double x, double y, double z, int amount, float radius, float speed, float gravity,
                             boolean customGravity) {
        Minecraft mc = Minecraft.getInstance();
        Optional<ParticleOptions> options = options(id);
        if (options.isEmpty() || mc.level == null) {
            return;
        }
        RandomSource random = mc.level.getRandom();
        for (int i = 0; i < amount; i++) {
            double px;
            double py;
            double pz;
            do {
                px = random.nextDouble() * 2 - 1;
                py = random.nextDouble() * 2 - 1;
                pz = random.nextDouble() * 2 - 1;
            } while (px * px + py * py + pz * pz > 1);
            double vx = random.nextGaussian();
            double vy = random.nextGaussian();
            double vz = random.nextGaussian();
            double length = Math.max(1.0E-4, Math.sqrt(vx * vx + vy * vy + vz * vz));
            Particle particle = mc.particleEngine.createParticle(options.get(), x + px * radius, y + py * radius, z + pz * radius,
                    vx / length * speed, vy / length * speed, vz / length * speed);
            if (particle != null) {
                // the constructor may have set its own speed: use ours
                particle.setParticleSpeed(vx / length * speed, vy / length * speed, vz / length * speed);
                if (customGravity) {
                    ((ParticleAccessor) particle).npc_assembler$setGravity(gravity);
                }
            }
        }
    }
}
