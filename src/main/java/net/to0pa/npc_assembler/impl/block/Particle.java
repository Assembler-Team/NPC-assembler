package net.to0pa.npc_assembler.impl.block;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.to0pa.npc_assembler.api.BlockContext;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import net.to0pa.npc_assembler.impl.network.PacketDistributor;
import net.to0pa.npc_assembler.impl.network.clientbound.ClientboundSpawnParticles;
import org.jetbrains.annotations.ApiStatus;

import java.util.Locale;

@ApiStatus.Internal
public final class Particle extends Program {
    public static final int MAX_AMOUNT = 500;
    public static final double MAX_RADIUS = 16;
    public static final double MAX_OFFSET = 32;

    public String particle;
    public double x;
    public double y;
    public double z;
    public int amount;
    public double radius;
    public double speed;
    public double gravity = Double.NaN;

    public Particle(String id, String particle, double x, double y, double z, int amount, double radius, double speed) {
        super(id);
        this.particle = particle;
        this.x = x;
        this.y = y;
        this.z = z;
        this.amount = clampAmount(amount);
        this.radius = clampRadius(radius);
        this.speed = clampSpeed(speed);
    }

    public static Particle createDefault() {
        return new Particle(null, "happy_villager", 0, 2.2, 0, 10, 0.5, 0.02);
    }

    public static int clampAmount(int amount) {
        return Mth.clamp(amount, 1, MAX_AMOUNT);
    }

    public static double clampRadius(double radius) {
        return Double.isNaN(radius) ? 0 : Mth.clamp(radius, 0, MAX_RADIUS);
    }

    public static double clampSpeed(double speed) {
        return Double.isNaN(speed) ? 0 : Mth.clamp(speed, 0, 5);
    }

    public static double clampOffset(double offset) {
        return Double.isNaN(offset) ? 0 : Mth.clamp(offset, -MAX_OFFSET, MAX_OFFSET);
    }

    public boolean hasGravity() {
        return !Double.isNaN(gravity);
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.PARTICLE;
    }

    @Override
    protected void write(ValueOutput output) {
        output.putString("particle", particle);
        if (x != 0) {
            output.putDouble("x", x);
        }
        if (y != 0) {
            output.putDouble("y", y);
        }
        if (z != 0) {
            output.putDouble("z", z);
        }
        if (amount != 10) {
            output.putInt("amount", amount);
        }
        if (radius != 0) {
            output.putDouble("radius", radius);
        }
        if (speed != 0) {
            output.putDouble("speed", speed);
        }
        if (hasGravity()) {
            output.putDouble("gravity", gravity);
        }
    }

    static Particle read(String id, ValueInput input) {
        Particle block = new Particle(id, input.getStringOr("particle", ""), clampOffset(input.getDoubleOr("x", 0)),
                clampOffset(input.getDoubleOr("y", 0)), clampOffset(input.getDoubleOr("z", 0)),
                input.getIntOr("amount", 10), input.getDoubleOr("radius", 0), input.getDoubleOr("speed", 0));
        double gravity = input.getDoubleOr("gravity", Double.NaN);
        block.gravity = Double.isNaN(gravity) ? Double.NaN : Mth.clamp(gravity, -5, 5);
        return block;
    }

    @Override
    public Particle copy() {
        Particle copy = new Particle(id, particle, x, y, z, amount, radius, speed);
        copy.gravity = gravity;
        return copy;
    }

    @Override
    public BlockResult run(BlockContext context) {
        Entity source = context.source();
        double px = source.getX() + x;
        double py = source.getY() + y;
        double pz = source.getZ() + z;
        ResourceLocation particleId = particle == null ? null : ResourceLocation.tryParse(particle.trim().toLowerCase(Locale.ROOT));
        if (particleId != null) {
            ClientboundSpawnParticles packet = new ClientboundSpawnParticles(
                    particleId, px, py, pz, amount, (float) radius, (float) speed,
                    hasGravity() ? (float) gravity : 0.0F, hasGravity());
            for (ServerPlayer target : context.level().players()) {
                if (target.distanceToSqr(px, py, pz) < 64 * 64) {
                    PacketDistributor.sendToPlayer(target, packet);
                }
            }
        }
        return BlockResult.next();
    }

}
