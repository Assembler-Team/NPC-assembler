package net.to0pa.npc_assembler.impl.server;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.api.NpcProgram;
import net.to0pa.npc_assembler.impl.block.NpcInfo;
import net.to0pa.npc_assembler.impl.item.NpcWandItem;
import net.to0pa.npc_assembler.impl.item.WandMode;
import net.to0pa.npc_assembler.impl.network.Packets;
import net.to0pa.npc_assembler.impl.network.serverbound.*;
import net.to0pa.npc_assembler.impl.npc.NpcBehavior;
import net.to0pa.npc_assembler.impl.npc.NpcHolder;
import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;
import java.util.Optional;

// Handles packets sent by clients, on the server thread.
@ApiStatus.Internal
public final class ServerPacketHandler {
    private static final double MAX_EDIT_DISTANCE_SQ = 64 * 64;

    private ServerPacketHandler() {}

    public static void program(ServerboundProgram packet, ServerPlayer player) {
        if (!player.canUseGameMasterBlocks()) {
            return;
        }
        CompoundTag tag;
        try {
            tag = Packets.decompress(packet.data());
        } catch (IOException | RuntimeException e) {
            NpcAssembler.LOGGER.warn("Invalid NPC program from {}", player.getName().getString(), e);
            return;
        }
        if (packet.test()) {
            testProgram(player, packet.entityId(), tag);
        } else {
            saveProgram(player, packet.entityId(), tag);
        }
    }

    private static void saveProgram(ServerPlayer player, int entityId, CompoundTag tag) {
        Optional<Entity> npc = editable(player, entityId);
        if (npc.isEmpty()) {
            return;
        }
        parse(tag, player).ifPresent(program -> {
            NpcHolder.set(npc.get(), program);
            NpcBehavior.apply(npc.get(), program.info);
            player.displayClientMessage(Component.translatable("npc_assembler.message.saved"), true);
        });
    }

    private static void testProgram(ServerPlayer player, int entityId, CompoundTag tag) {
        Optional<Entity> npc = editable(player, entityId);
        if (npc.isEmpty()) {
            return;
        }
        parse(tag, player).ifPresent(program -> DialogManager.startTest(player, program, npc.get()));
    }

    public static void removeNpc(ServerboundRemoveNpc packet, ServerPlayer player) {
        Optional<Entity> npc = editable(player, packet.entityId());
        if (npc.isPresent() && NpcHolder.isNpc(npc.get())) {
            NpcHolder.get(npc.get()).ifPresent(program -> {
                NpcInfo info = program.info;
                NpcHolder.set(npc.get(), null);
                NpcBehavior.clear(npc.get(), info);
                player.displayClientMessage(Component.translatable("npc_assembler.message.removed"), true);
            });
        }
    }

    public static void chooseAnswer(ServerboundChooseAnswer packet, ServerPlayer player) {
        DialogManager.choose(player, packet.sequence(), packet.answer());
    }

    public static void exitDialog(ServerboundExitDialog packet, ServerPlayer player) {
        DialogManager.exit(player, packet.sequence());
    }

    public static void setWandMode(ServerboundSetWandMode packet, ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof NpcWandItem)) {
            return;
        }
        WandMode mode = packet.mode();
        if (mode != NpcWandItem.mode(held)) {
            NpcWandItem.setMode(held, mode);
        }
    }

    private static Optional<Entity> editable(ServerPlayer player, int entityId) {
        if (!player.canUseGameMasterBlocks()) {
            player.displayClientMessage(Component.translatable("npc_assembler.message.no_permission"), true);
            return Optional.empty();
        }
        Entity entity = player.level().getEntity(entityId);
        if (entity == null || entity instanceof Player || entity.distanceToSqr(player) > MAX_EDIT_DISTANCE_SQ) {
            return Optional.empty();
        }
        return Optional.of(entity);
    }

    private static Optional<NpcProgram> parse(CompoundTag tag, ServerPlayer player) {
        try {
            return Optional.of(NpcProgram.load(tag));
        } catch (RuntimeException e) {
            NpcAssembler.LOGGER.warn("Invalid NPC program from {}", player.getName().getString(), e);
            return Optional.empty();
        }
    }
}
