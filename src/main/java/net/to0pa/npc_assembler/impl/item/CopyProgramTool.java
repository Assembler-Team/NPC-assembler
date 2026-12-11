package net.to0pa.npc_assembler.impl.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.to0pa.npc_assembler.api.NpcProgram;
import net.to0pa.npc_assembler.impl.block.NpcInfo;
import net.to0pa.npc_assembler.impl.npc.NpcHolder;
import net.to0pa.npc_assembler.impl.util.KeyText;
import org.jetbrains.annotations.ApiStatus;

import java.util.Optional;

// The Copy program mode of the wand: right-click an NPC to copy its blocks, then other entities to paste them.
// Only the program moves: the target keeps its own name, look, home and settings (or gets fresh ones if it was not an NPC yet).
@ApiStatus.Internal
public final class CopyProgramTool {
    private static final String KEY = "item.npc_assembler.npc_wand.mode.copy_program";
    private static final String PROGRAM_KEY = "program";

    private CopyProgramTool() {}

    public static Optional<CompoundTag> pick(ServerPlayer player, Entity source) {
        Optional<NpcProgram> program = NpcHolder.get(source);
        if (program.isEmpty()) {
            player.displayClientMessage(Component.translatable("npc_assembler.message.not_npc"), true);
            return Optional.empty();
        }
        String name = nameOf(source, program.get());
        CompoundTag data = new CompoundTag();
        data.putString(NpcTool.NAME_KEY, name);
        data.put(PROGRAM_KEY, program.get().save());
        player.displayClientMessage(Component.translatable(KEY + ".picked", name, KeyText.icon("mouse_right")), true);
        return Optional.of(data);
    }

    public static void paste(ServerPlayer player, Entity target, CompoundTag data) {
        if (!data.contains(PROGRAM_KEY, Tag.TAG_COMPOUND)) {
            player.displayClientMessage(Component.translatable("npc_assembler.message.pick_npc_first", KeyText.icon("mouse_right")), true);
            return;
        }
        NpcProgram copied = NpcProgram.load(data.getCompound(PROGRAM_KEY));
        NpcProgram program = NpcHolder.get(target).map(NpcProgram::copy).orElseGet(() -> fresh(target));
        program.script = copied.script;
        program.loose = copied.loose;
        program.baseX = copied.baseX;
        program.baseY = copied.baseY;
        // how Walk positions are read belongs with the blocks, so they keep working around the new home
        program.info.relative = copied.info.relative;
        if (!program.info.hasHome) {
            program.info.setHome(target.getBlockX(), target.getBlockY(), target.getBlockZ());
        }
        NpcHolder.set(target, program);
        // use counters are keyed on block ids, which came along with the copy
        NpcHolder.resetUses(target);
        player.displayClientMessage(Component.translatable(KEY + ".done", data.getString(NpcTool.NAME_KEY), nameOf(target, program)), true);
    }

    // Info for an entity that was not an NPC yet, like the editor makes when it first opens one.
    private static NpcProgram fresh(Entity target) {
        NpcProgram program = new NpcProgram();
        program.info = new NpcInfo();
        program.info.name = target.getName().getString();
        return program;
    }

    private static String nameOf(Entity entity, NpcProgram program) {
        return program.info.name.isBlank() ? entity.getName().getString() : program.info.name;
    }
}
