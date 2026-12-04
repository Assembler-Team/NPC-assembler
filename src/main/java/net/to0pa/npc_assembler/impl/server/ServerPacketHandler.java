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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// Handles packets sent by clients, on the server thread.
@ApiStatus.Internal
public final class ServerPacketHandler {
    private static final double MAX_EDIT_DISTANCE_SQ = 64 * 64;

    private ServerPacketHandler() {}

    private static final Map<UUID, Upload> UPLOADS = new HashMap<>();

    private static final class Upload {
        final ServerboundProgramPart first;
        final byte[][] parts;
        int received;

        Upload(ServerboundProgramPart first) {
            this.first = first;
            this.parts = new byte[first.parts()][];
        }
    }

    public static void programPart(ServerboundProgramPart packet, ServerPlayer player) {
        if (!player.canUseGameMasterBlocks() || packet.parts() < 1 || packet.parts() > ServerboundProgramPart.MAX_PARTS
                || packet.part() < 0 || packet.part() >= packet.parts()) {
            UPLOADS.remove(player.getUUID());
            return;
        }
        Upload upload = UPLOADS.get(player.getUUID());
        if (packet.part() == 0 || upload == null || upload.first.parts() != packet.parts()
                || upload.first.entityId() != packet.entityId() || upload.first.test() != packet.test()) {
            upload = new Upload(packet);
            UPLOADS.put(player.getUUID(), upload);
        }
        if (upload.parts[packet.part()] == null) {
            upload.parts[packet.part()] = packet.data();
            upload.received++;
        }
        if (upload.received < upload.parts.length) {
            return;
        }
        UPLOADS.remove(player.getUUID());
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        for (byte[] part : upload.parts) {
            all.writeBytes(part);
        }
        CompoundTag tag;
        try {
            tag = Packets.decompress(all.toByteArray());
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

    static void clearUploads() {
        UPLOADS.clear();
    }

    public static void forget(ServerPlayer player) {
        UPLOADS.remove(player.getUUID());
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
