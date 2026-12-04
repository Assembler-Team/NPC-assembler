package net.to0pa.npc_assembler.impl.block;

import com.mojang.serialization.Codec;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.to0pa.npc_assembler.api.BlockContext;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@ApiStatus.Internal
public final class Command extends Program {
    public enum RunAs implements StringRepresentable {
        PLAYER,
        SERVER;

        public static final Codec<RunAs> CODEC = StringRepresentable.fromEnum(RunAs::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public String translationKey() {
            return "npc_assembler.run_as." + getSerializedName();
        }
    }

    public List<String> commands;
    public RunAs runAs;

    public Command(String id, List<String> commands, RunAs runAs) {
        super(id);
        this.commands = commands;
        this.runAs = runAs;
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.COMMAND;
    }

    @Override
    protected void write(ValueOutput output) {
        writeStrings(output, "commands", commands);
        if (runAs != RunAs.SERVER) {
            output.store("run_as", RunAs.CODEC, runAs);
        }
    }

    static Command read(String id, ValueInput input) {
        RunAs runAs = input.read("run_as", RunAs.CODEC).orElse(RunAs.SERVER);
        return new Command(id, readStrings(input, "commands"), runAs);
    }

    @Override
    public Command copy() {
        return new Command(id, new ArrayList<>(commands), runAs);
    }

    public static Command createDefault() {
        return new Command(null, new ArrayList<>(List.of("say Hello ${player}")), RunAs.SERVER);
    }

    @Override
    public BlockResult run(BlockContext context) {
        MinecraftServer server = context.server();
        ServerPlayer player = context.player();
        CommandSourceStack source;
        if (runAs == RunAs.PLAYER) {
            source = player.createCommandSourceStack();
        } else {
            source = server.createCommandSourceStack().withPosition(context.source().position()).withLevel(context.level());
        }
        source = source.withPermission(4).withSuppressedOutput();
        for (String raw : commands) {
            String command = raw.trim();
            if (command.isEmpty()) {
                continue;
            }
            if (command.startsWith("/")) {
                command = command.substring(1);
            }
            server.getCommands().performPrefixedCommand(source, context.fill(command));
            if (context.isFinished()) {
                break; // a command ended the dialog (for example /dialog end)
            }
        }
        return BlockResult.next();
    }

}
