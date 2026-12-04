package net.to0pa.npc_assembler.impl.network;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.ApiStatus;

import java.util.Objects;

// Sends clientbound (S2C) packets to one player. Oversized packets are split automatically (see LargePayloads).
@ApiStatus.Internal
public final class PacketDistributor {
    private PacketDistributor() {}

    public static void sendToPlayer(ServerPlayer player, NpcPacket packet) {
        Objects.requireNonNull(player, "Server player cannot be null");
        Objects.requireNonNull(packet, "Packet cannot be null");
        LargePayloads.sendToPlayer(player, packet);
    }
}
