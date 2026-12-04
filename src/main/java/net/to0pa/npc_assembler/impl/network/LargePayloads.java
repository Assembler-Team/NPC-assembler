package net.to0pa.npc_assembler.impl.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.Platform;
import net.to0pa.npc_assembler.impl.network.clientbound.ClientboundLargePart;
import net.to0pa.npc_assembler.impl.network.serverbound.ServerboundLargePart;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

// Splits packets over 32000 bytes into 30000-byte chunks and reassembles them, so big packets never hit
// vanilla's ~32 KB payload limit, which disconnects the player.
@ApiStatus.Internal
public final class LargePayloads {
    // Vanilla disconnects above 32767 bytes. At or under this the packet goes whole.
    public static final int MAX_UNSPLIT = 32000;
    public static final int MAX_PART = 30000;
    public static final int MAX_TOTAL = 8 << 20;
    private static final int MAX_PARTS = MAX_TOTAL / MAX_PART;

    private static final Map<UUID, Assembly> SERVER_PARTS = new HashMap<>();
    private static final Map<String, Assembly> CLIENT_PARTS = new HashMap<>();

    private LargePayloads() {}

    // Sends a packet to the server, splitting oversized ones. Client side only (the transport needs client classes).
    public static void sendToServer(NpcPacket packet, Consumer<NpcPacket> transport) {
        send(null, packet, Side.TO_SERVER, transport);
    }

    public static void sendToPlayer(ServerPlayer player, NpcPacket packet) {
        send(player, packet, Side.TO_PLAYER, part -> Platform.INSTANCE.sendToPlayer(player, part));
    }

    private static void send(@Nullable ServerPlayer player, NpcPacket packet, Side side, Consumer<NpcPacket> transport) {
        RegistryFriendlyByteBuf buffer = Platform.INSTANCE.createPacketBuffer(player);
        encode(packet, buffer);
        int size = buffer.readableBytes();
        if (size <= MAX_UNSPLIT) {
            buffer.release();
            transport.accept(packet);
            return;
        }
        if (size > MAX_TOTAL) {
            buffer.release();
            NpcAssembler.LOGGER.warn("Dropping {} packet of {} bytes, over the {} byte limit", packet.type().id(), size, MAX_TOTAL);
            return;
        }
        byte[] data = new byte[size];
        buffer.readBytes(data);
        buffer.release();
        int parts = (size + MAX_PART - 1) / MAX_PART;
        String payloadId = packet.type().id().toString();
        for (int i = 0; i < parts; i++) {
            byte[] chunk = Arrays.copyOfRange(data, i * MAX_PART, Math.min(size, (i + 1) * MAX_PART));
            NpcPacket part;
            if (side == Side.TO_SERVER) {
                part = new ServerboundLargePart(payloadId, i, parts, chunk);
            } else {
                part = new ClientboundLargePart(payloadId, i, parts, chunk);
            }
            transport.accept(part);
        }
    }

    // Only players who may edit NPCs have anything big to send, so parts from anyone else are dropped.
    // Each player has at most one packet being reassembled, which bounds the memory they can hold.
    public static void onServerboundPart(ServerboundLargePart part, ServerPlayer player) {
        UUID playerId = player.getUUID();
        if (!player.canUseGameMasterBlocks() || !valid(part.payloadId(), part.part(), part.parts())) {
            SERVER_PARTS.remove(playerId);
            return;
        }
        Assembly assembly = SERVER_PARTS.get(playerId);
        if (part.part() == 0) {
            assembly = new Assembly(part.payloadId(), part.parts());
            SERVER_PARTS.put(playerId, assembly);
        }
        if (assembly == null || !assembly.add(part.payloadId(), part.part(), part.parts(), part.data())) {
            SERVER_PARTS.remove(playerId);
            return;
        }
        if (!assembly.complete()) {
            return;
        }
        SERVER_PARTS.remove(playerId);
        RegistryFriendlyByteBuf buffer = Platform.INSTANCE.createPacketBuffer(player);
        buffer.writeBytes(assembly.bytes());
        dispatch(part.payloadId(), buffer, (type, packet) -> PacketRegistry.dispatchServerbound(type, packet, player));
    }

    public static void onClientboundPart(ClientboundLargePart part) {
        if (!valid(part.payloadId(), part.part(), part.parts())) {
            CLIENT_PARTS.remove(part.payloadId());
            return;
        }
        Assembly assembly = CLIENT_PARTS.get(part.payloadId());
        // part 0 always starts over, so leftovers of a transfer cut off by a disconnect are not mixed in
        if (part.part() == 0) {
            assembly = new Assembly(part.payloadId(), part.parts());
            CLIENT_PARTS.put(part.payloadId(), assembly);
        }
        if (assembly == null || !assembly.add(part.payloadId(), part.part(), part.parts(), part.data())) {
            CLIENT_PARTS.remove(part.payloadId());
            return;
        }
        if (!assembly.complete()) {
            return;
        }
        CLIENT_PARTS.remove(part.payloadId());
        RegistryFriendlyByteBuf buffer = Platform.INSTANCE.createPacketBuffer(null);
        buffer.writeBytes(assembly.bytes());
        dispatch(part.payloadId(), buffer, PacketRegistry::dispatchClientbound);
    }

    // Drops what the player had sent of an unfinished packet.
    public static void forget(ServerPlayer player) {
        SERVER_PARTS.remove(player.getUUID());
    }

    public static void clearServerParts() {
        SERVER_PARTS.clear();
    }

    // Checked before anything is allocated: parts comes from the other side and sizes an array.
    private static boolean valid(String payloadId, int part, int parts) {
        if (parts <= 0 || parts > MAX_PARTS || part < 0 || part >= parts) {
            NpcAssembler.LOGGER.warn("Dropping part {} of {} of split packet {}", part, parts, payloadId);
            return false;
        }
        return true;
    }

    // Decodes the reassembled bytes, releases buffer and hands the packet to action.
    private static void dispatch(String payloadId, RegistryFriendlyByteBuf buffer,
                                 BiConsumer<CustomPacketPayload.Type<?>, NpcPacket> action) {
        Optional<CustomPacketPayload.Type<?>> type = PacketRegistry.typeForId(ResourceLocation.tryParse(payloadId));
        if (type.isEmpty()) {
            NpcAssembler.LOGGER.warn("Dropping split packet of unknown type {}", payloadId);
            buffer.release();
            return;
        }
        NpcPacket packet;
        try {
            packet = decode(type.get(), buffer);
        } catch (RuntimeException e) {
            NpcAssembler.LOGGER.warn("Dropping split packet {} that could not be decoded", payloadId, e);
            return;
        } finally {
            buffer.release();
        }
        action.accept(type.get(), packet);
    }

    private static void encode(NpcPacket packet, RegistryFriendlyByteBuf buffer) {
        PacketRegistry.codecForType(packet.type()).encode(buffer, packet);
    }

    private static NpcPacket decode(CustomPacketPayload.Type<?> type, RegistryFriendlyByteBuf buffer) {
        return PacketRegistry.codecForType(type).decode(buffer);
    }

    private enum Side {
        TO_SERVER, TO_PLAYER
    }

    private static final class Assembly {
        private final String payloadId;
        private final byte[][] chunks;
        private int received;

        Assembly(String payloadId, int parts) {
            this.payloadId = payloadId;
            this.chunks = new byte[parts][];
        }

        // False when the part does not belong to this packet or was already received.
        boolean add(String partPayloadId, int index, int parts, byte[] data) {
            if (!payloadId.equals(partPayloadId) || parts != chunks.length || chunks[index] != null) {
                return false;
            }
            chunks[index] = data;
            received++;
            return true;
        }

        boolean complete() {
            return received == chunks.length;
        }

        byte[] bytes() {
            int total = 0;
            for (byte[] chunk : chunks) {
                total += chunk.length;
            }
            byte[] data = new byte[total];
            int offset = 0;
            for (byte[] chunk : chunks) {
                System.arraycopy(chunk, 0, data, offset, chunk.length);
                offset += chunk.length;
            }
            return data;
        }
    }
}
