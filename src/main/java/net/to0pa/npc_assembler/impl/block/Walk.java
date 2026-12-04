package net.to0pa.npc_assembler.impl.block;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.to0pa.npc_assembler.api.BlockContext;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import net.to0pa.npc_assembler.impl.server.NpcWalks;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class Walk extends Program {
    public int x;
    public int y;
    public int z;
    public boolean followPlayer;
    public boolean waitArrival;
    public double speed = 1.0;
    public boolean returnAfter;
    public boolean teleport;

    public static final double MIN_SPEED = 0.1;
    public static final double MAX_SPEED = 5.0;

    public Walk(String id, int x, int y, int z, boolean followPlayer, boolean waitArrival) {
        super(id);
        this.x = x;
        this.y = y;
        this.z = z;
        this.followPlayer = followPlayer;
        this.waitArrival = waitArrival;
    }

    public static Walk createDefault() {
        return new Walk(null, 0, 64, 0, false, true);
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.WALK;
    }

    @Override
    protected void write(ValueOutput output) {
        output.store("pos", BlockPos.CODEC, new BlockPos(x, y, z));
        if (followPlayer) {
            output.putBoolean("follow_player", true);
        }
        if (waitArrival) {
            output.putBoolean("wait_arrival", true);
        }
        if (speed != 1.0) {
            output.putDouble("speed", speed);
        }
        if (returnAfter) {
            output.putBoolean("return_after", true);
        }
        if (teleport) {
            output.putBoolean("teleport", true);
        }
    }

    public static double clampSpeed(double speed) {
        return Double.isNaN(speed) ? 1.0 : Mth.clamp(speed, MIN_SPEED, MAX_SPEED);
    }

    static Walk read(String id, ValueInput input) {
        BlockPos pos = input.read("pos", BlockPos.CODEC).orElse(BlockPos.ZERO);
        Walk block = new Walk(id, pos.getX(), pos.getY(), pos.getZ(),
                input.getBooleanOr("follow_player", false), input.getBooleanOr("wait_arrival", false));
        block.speed = clampSpeed(input.getDoubleOr("speed", 1.0));
        block.returnAfter = input.getBooleanOr("return_after", false);
        block.teleport = input.getBooleanOr("teleport", false);
        return block;
    }

    @Override
    public Walk copy() {
        Walk copy = new Walk(id, x, y, z, followPlayer, waitArrival);
        copy.speed = speed;
        copy.returnAfter = returnAfter;
        copy.teleport = teleport;
        return copy;
    }

    private static final class WalkBack {
        BlockPos start;
        BlockPos origin;
        double speed = 1.0;
        boolean teleport;
    }

    @Override
    public BlockResult run(BlockContext context) {
        Entity npc = context.npc();
        if (npc == null) {
            return BlockResult.next(); // testing without an NPC
        }
        WalkBack back = context.data("npc_assembler:walk_back", () -> {
            WalkBack created = new WalkBack();
            context.onEnd(() -> {
                if (created.origin != null && !npc.isRemoved()) {
                    if (created.teleport) {
                        NpcWalks.teleport(npc, created.origin, null);
                    } else {
                        NpcWalks.start(npc, created.origin, null, created.speed);
                    }
                }
            });
            return created;
        });
        if (back.start == null) {
            back.start = npc.blockPosition();
        }
        if (returnAfter) {
            back.origin = back.start;
            back.speed = speed;
            back.teleport = teleport;
        }
        BlockPos target = context.program().info.resolve(x, y, z, back.start);
        if (teleport) {
            NpcWalks.teleport(npc, target,
                    followPlayer ? context.player() : null);
            return BlockResult.next();
        }
        NpcWalks.start(npc, target,
                followPlayer ? context.player() : null, speed);
        if (!waitArrival) {
            return BlockResult.next();
        }
        // following: the player has to move, so the dialog pauses. Otherwise only the box is hidden,
        // like a cinematic: the player stays frozen and looking at the NPC (when those are on)
        return BlockResult.waitUntil(() -> !NpcWalks.isWalking(npc), !followPlayer);
    }

}
