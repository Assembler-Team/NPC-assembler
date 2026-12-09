package net.to0pa.npc_assembler.impl.server;

import net.minecraft.server.MinecraftServer;
import net.to0pa.npc_assembler.NpcAssembler;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// Undo actions of the World blocks ("go back to normal"), run a set number of ticks after a chat ended.
// Due actions run in the order they were scheduled. Pending ones are dropped when the server stops.
@ApiStatus.Internal
public final class WorldRestores {
    private static final List<Pending> PENDING = new ArrayList<>();
    private static long currentTick;

    private record Pending(long dueTick, Runnable action) {}

    private WorldRestores() {}

    // Runs action in delayTicks server ticks (at the end of this tick when 0 or less).
    public static void schedule(int delayTicks, Runnable action) {
        PENDING.add(new Pending(currentTick + Math.max(0, delayTicks), action));
    }

    public static void tick(MinecraftServer server) {
        currentTick++;
        if (PENDING.isEmpty()) {
            return;
        }
        List<Runnable> due = new ArrayList<>();
        Iterator<Pending> iterator = PENDING.iterator();
        while (iterator.hasNext()) {
            Pending pending = iterator.next();
            if (pending.dueTick() <= currentTick) {
                due.add(pending.action());
                iterator.remove();
            }
        }
        for (Runnable action : due) {
            try {
                action.run();
            } catch (RuntimeException e) {
                NpcAssembler.LOGGER.error("Could not restore the world after an NPC chat", e);
            }
        }
    }

    public static void clear() {
        PENDING.clear();
        currentTick = 0;
    }
}
