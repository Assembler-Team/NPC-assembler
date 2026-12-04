package net.to0pa.npc_assembler.client.impl;

import net.minecraft.nbt.CompoundTag;
import net.to0pa.npc_assembler.client.PlatformClient;
import net.to0pa.npc_assembler.impl.network.LargePayloads;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import net.to0pa.npc_assembler.impl.network.Packets;
import net.to0pa.npc_assembler.impl.network.serverbound.ServerboundProgramPart;
import org.jetbrains.annotations.ApiStatus;

import java.util.Arrays;
import java.util.Objects;

// Sends serverbound (C2S) packets. Lives in the client source set (the transport needs client classes).
// oversized packets are split automatically (see LargePayloads).
@ApiStatus.Internal
public final class ClientPacketDistributor {
    private ClientPacketDistributor() {}

    public static void sendToServer(NpcPacket packet) {
        Objects.requireNonNull(packet, "Packet cannot be null");
        LargePayloads.sendToServer(packet, PlatformClient.INSTANCE::sendToServer);
    }

    // Sends one part of a compressed program per packet. Parts exist because a packet may not exceed 32 KB.
    public static void sendProgram(boolean test, int entityId, CompoundTag program) {
        byte[] bytes = Packets.compress(program);
        int parts = Math.max(1, (bytes.length + ServerboundProgramPart.PART_SIZE - 1) / ServerboundProgramPart.PART_SIZE);
        for (int i = 0; i < parts; i++) {
            int from = i * ServerboundProgramPart.PART_SIZE;
            byte[] data = Arrays.copyOfRange(bytes, from, Math.min(bytes.length, from + ServerboundProgramPart.PART_SIZE));
            sendToServer(new ServerboundProgramPart(test, entityId, i, parts, data));
        }
    }
}
