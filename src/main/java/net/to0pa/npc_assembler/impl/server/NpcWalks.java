package net.to0pa.npc_assembler.impl.server;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import net.to0pa.npc_assembler.mixin.MobAccessor;
import org.jetbrains.annotations.ApiStatus;

import java.util.*;

@ApiStatus.Internal
public final class NpcWalks {
    public static final double FOLLOW_RADIUS = 4.0;
    private static final double FOLLOW_PULL = 2.0;
    private static final double FOLLOW_TELEPORT = FOLLOW_RADIUS + 0.5;
    private static final double FINAL_APPROACH = 2.0;
    private static final double SPEED = 0.6;
    private static final double VILLAGER_SPEED = 0.5;
    private static final double SLIDE_SPEED = 0.15;
    private static final int STUCK_TICKS = 100;

    private static final class Walk {
        final Entity npc;
        final BlockPos target;
        final Vec3 targetPos;
        final UUID follower;
        final boolean restoreNoAi;
        final double speed;
        final Deque<Vec3> trail = new ArrayDeque<>();
        double bestDistance = Double.MAX_VALUE;
        Vec3 lastPos;
        Vec3 velocity = Vec3.ZERO;
        int farTicks;
        int stuck;
        boolean done;

        Walk(Entity npc, BlockPos target, UUID follower, boolean restoreNoAi, double speed) {
            this.speed = speed;
            this.npc = npc;
            this.target = target;
            this.targetPos = Vec3.atBottomCenterOf(target);
            this.follower = follower;
            this.restoreNoAi = restoreNoAi;
        }
    }

    private static final Map<UUID, Walk> WALKS = new HashMap<>();

    private NpcWalks() {}

    public static void start(Entity npc, BlockPos target, ServerPlayer follower, double speed) {
        Walk old = WALKS.remove(npc.getUUID());
        boolean noAi = old != null ? old.restoreNoAi : npc instanceof Mob mob && mob.isNoAi();
        if (old != null) {
            old.done = true;
        }
        Walk walk = new Walk(npc, target, follower == null ? null : follower.getUUID(), noAi, speed);
        walk.trail.push(npc.position());
        walk.lastPos = npc.position();
        if (npc instanceof Mob mob) {
            mob.setNoAi(false);
            pauseOwnAi(mob);
            mob.getNavigation().moveTo(walk.targetPos.x, walk.targetPos.y, walk.targetPos.z, pathSpeed(mob, speed));
        }
        WALKS.put(npc.getUUID(), walk);
    }

    // Teleports the NPC to the middle of target. With follower, puts the player 1.5 blocks away on the side they came from.
    public static void teleport(Entity npc, BlockPos target, ServerPlayer follower) {
        teleport(npc, Vec3.atBottomCenterOf(target), follower);
    }

    public static void teleport(Entity npc, Vec3 to, ServerPlayer follower) {
        Walk old = WALKS.remove(npc.getUUID());
        if (old != null) {
            stop(old);
        }
        npc.teleportTo(to.x, to.y, to.z);
        npc.setDeltaMovement(Vec3.ZERO);
        if (npc instanceof Mob mob) {
            mob.getNavigation().stop();
        }
        if (follower != null && follower.level() == npc.level()) {
            Vec3 away = new Vec3(follower.getX() - to.x, 0, follower.getZ() - to.z);
            away = away.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : away.normalize();
            Vec3 spot = to.add(away.scale(1.5));
            follower.teleportTo(spot.x, to.y, spot.z);
        }
    }

    public static boolean isWalking(Entity npc) {
        return !WALKS.isEmpty() && WALKS.containsKey(npc.getUUID());
    }

    public static void tick(MinecraftServer server) {
        if (WALKS.isEmpty()) {
            return;
        }
        Iterator<Walk> it = WALKS.values().iterator();
        while (it.hasNext()) {
            Walk walk = it.next();
            if (walk.npc.isRemoved() || step(walk)) {
                stop(walk);
                it.remove();
            } else if (walk.follower != null) {
                ServerPlayer player = server.getPlayerList().getPlayer(walk.follower);
                if (player != null && player.isAlive() && player.level() == walk.npc.level()) {
                    follow(walk, player);
                }
            }
        }
    }

    private static final Goal.Flag[] CONTROL_FLAGS = {Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.TARGET, Goal.Flag.JUMP};

    // Pauses the mob's own move/look/target goals during the walk, so it doesn't attack or wander off.
    private static void pauseOwnAi(Mob mob) {
        for (GoalSelector selector : ownSelectors(mob)) {
            for (Goal.Flag flag : CONTROL_FLAGS) {
                selector.disableControlFlag(flag);
            }
        }
        forgetTarget(mob);
    }

    private static void resumeOwnAi(Mob mob) {
        for (GoalSelector selector : ownSelectors(mob)) {
            for (Goal.Flag flag : CONTROL_FLAGS) {
                selector.enableControlFlag(flag);
            }
        }
        forgetTarget(mob);
    }

    private static GoalSelector[] ownSelectors(Mob mob) {
        return new GoalSelector[]{((MobAccessor) mob).npc_assembler$goals(), ((MobAccessor) mob).npc_assembler$targets()};
    }

    // Scales path speed so every mob walks like a villager at the same block speed.
    private static double pathSpeed(Mob mob, double speed) {
        double own = mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
        return SPEED * speed * Mth.clamp(VILLAGER_SPEED / Math.max(own, 0.01), 0.25, 4.0);
    }

    private static void forgetTarget(Mob mob) {
        mob.setTarget(null);
        if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET); // brain mobs (piglins, hoglins...)
        }
    }

    private static boolean step(Walk walk) {
        Entity npc = walk.npc;
        if (npc instanceof Mob mob) {
            forgetTarget(mob);
        }
        Vec3 pos = npc.position();
        walk.velocity = new Vec3(pos.x - walk.lastPos.x, 0, pos.z - walk.lastPos.z);
        walk.lastPos = pos;
        if (pos.distanceToSqr(walk.trail.peek()) > 0.25) {
            walk.trail.push(pos);
            while (walk.trail.size() > 64) {
                walk.trail.removeLast();
            }
        }
        double dx = walk.targetPos.x - pos.x;
        double dz = walk.targetPos.z - pos.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        double dy = Math.abs(walk.targetPos.y - pos.y);
        if (flat < 0.15 && dy < 1.5) {
            npc.setPos(walk.targetPos.x, pos.y, walk.targetPos.z);
            return true;
        }
        double distance = pos.distanceTo(walk.targetPos);
        if (distance < walk.bestDistance - 0.5) {
            walk.bestDistance = distance;
            walk.stuck = 0;
        } else if (++walk.stuck > STUCK_TICKS) {
            npc.teleportTo(walk.targetPos.x, walk.targetPos.y, walk.targetPos.z);
            return true;
        }
        if (npc instanceof Mob mob && flat < FINAL_APPROACH && dy < 1.5) {
            // the path got it here: fast walks overshoot the last path point and circle around it, so
            // step straight onto the target, slowing down on the way
            mob.getNavigation().stop();
            if (mob.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED)) {
                mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            }
            double move = Math.min(flat, Math.max(0.05, Math.min(0.25 * walk.speed, flat * 0.5)));
            mob.setDeltaMovement(dx / flat * move, mob.getDeltaMovement().y, dz / flat * move);
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
            mob.setYRot(yaw);
            mob.setYBodyRot(yaw);
            mob.setYHeadRot(yaw);
        } else if (npc instanceof Mob mob) {
            if (mob.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED)) {
                // keeps brain mobs (villagers...) from picking a walk target of their own
                mob.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(walk.target, (float) pathSpeed(mob, walk.speed), 0));
            }
            if (mob.getNavigation().isDone() || !walk.target.equals(mob.getNavigation().getTargetPos())) {
                mob.getNavigation().moveTo(walk.targetPos.x, walk.targetPos.y, walk.targetPos.z, pathSpeed(mob, walk.speed));
            }
        } else {
            double move = Math.min(SLIDE_SPEED * walk.speed, distance);
            Vec3 dir = walk.targetPos.subtract(pos).normalize().scale(move);
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
            npc.moveTo(pos.x + dir.x, pos.y + dir.y, pos.z + dir.z, yaw, npc.getXRot());
            npc.setYHeadRot(yaw);
        }
        return false;
    }

    // Pulls the player along at the NPC's speed (plus catch-up with distance). Only a stuck player is put back on the path.
    private static void follow(Walk walk, ServerPlayer player) {
        Vec3 npcPos = walk.npc.position();
        double distance = player.position().distanceTo(npcPos);
        walk.farTicks = distance > FOLLOW_TELEPORT ? walk.farTicks + 1 : 0;
        if (walk.farTicks > 10) {
            walk.farTicks = 0;
            // the NPC's own path is free of obstacles: put the player on it, a little behind the NPC
            Vec3 spot = walk.trail.peekLast();
            for (Vec3 point : walk.trail) {
                spot = point;
                if (point.distanceTo(npcPos) >= FOLLOW_PULL) {
                    break;
                }
            }
            player.connection.teleport(spot.x, spot.y, spot.z, player.getYRot(), player.getXRot());
        } else if (distance > FOLLOW_PULL) {
            // aim a little ahead of the NPC, since the player's position reaches the server late
            Vec3 aim = npcPos.add(walk.velocity.scale(2));
            Vec3 dir = new Vec3(aim.x - player.getX(), 0, aim.z - player.getZ()).normalize();
            double npcSpeed = walk.velocity.length();
            double speed = Math.min(2.0, npcSpeed * 1.1 + (distance - FOLLOW_PULL) * 0.5);
            double vy = player.getDeltaMovement().y;
            if (player.horizontalCollision && player.onGround()) {
                vy = 0.42; // jump up a block in the way
            }
            player.setDeltaMovement(dir.x * speed, vy, dir.z * speed);
            player.hurtMarked = true;
        }
    }

    private static void stop(Walk walk) {
        walk.done = true;
        if (walk.npc instanceof Mob mob && !mob.isRemoved()) {
            mob.getNavigation().stop();
            if (mob.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED)) {
                mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            }
            resumeOwnAi(mob);
            mob.setNoAi(walk.restoreNoAi);
            mob.setDeltaMovement(Vec3.ZERO.add(0, mob.getDeltaMovement().y, 0));
        }
    }

    public static void clear() {
        for (Walk walk : WALKS.values()) {
            stop(walk);
        }
        WALKS.clear();
    }
}
