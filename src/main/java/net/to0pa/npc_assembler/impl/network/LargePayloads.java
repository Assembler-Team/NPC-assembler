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
import java.util.function.Consumer;

// Splits packets over 32000 bytes into 30000-byte chunks and reassembles them, so big packets never hit
// vanilla's ~32 KB payload limit, which disconnects the player.
@ApiStatus.Internal
public final class LargePayloads {
    // Vanilla disconnects above 32767 bytes. At or under this the packet goes whole.
    public static final int MAX_UNSPLIT = 32000;
    public static final int MAX_PART = 30000;
    public static final int MAX_TOTAL = 8 << 20;

    private static final Map<UUID, Map<String, Assembly>> SERVER_PARTS = new HashMap<>();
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

    public static void onServerboundPart(ServerboundLargePart part, ServerPlayer player) {
        Map<String, Assembly> byPayload = SERVER_PARTS.computeIfAbsent(player.getUUID(), key -> new HashMap<>());
        Assembly assembly = byPayload.computeIfAbsent(part.payloadId(), key -> new Assembly(part.parts()));
        if (!valid(part.parts()) || !assembly.add(part.part(), part.data())) {
            return;
        }
        if (!assembly.complete()) {
            return;
        }
        byPayload.remove(part.payloadId());
        RegistryFriendlyByteBuf buffer = Platform.INSTANCE.createPacketBuffer(player);
        buffer.writeBytes(assembly.bytes());
        dispatch(part.payloadId(), type -> PacketRegistry.dispatchServerbound(type, decode(type, buffer), player));
        buffer.release();
    }

    public static void onClientboundPart(ClientboundLargePart part) {
        Assembly assembly = CLIENT_PARTS.computeIfAbsent(part.payloadId(), key -> new Assembly(part.parts()));
        if (!valid(part.parts()) || !assembly.add(part.part(), part.data())) {
            return;
        }
        if (!assembly.complete()) {
            return;
        }
        CLIENT_PARTS.remove(part.payloadId());
        RegistryFriendlyByteBuf buffer = Platform.INSTANCE.createPacketBuffer(null);
        buffer.writeBytes(assembly.bytes());
        dispatch(part.payloadId(), type -> PacketRegistry.dispatchClientbound(type, decode(type, buffer)));
        buffer.release();
    }

    private static boolean valid(int parts) {
        if (parts <= 0 || parts * (long) MAX_PART > MAX_TOTAL) {
            NpcAssembler.LOGGER.warn("Dropping split packet with {} parts, over the {} byte limit", parts, MAX_TOTAL);
            return false;
        }
        return true;
    }

    private static void dispatch(String payloadId, Consumer<CustomPacketPayload.Type<?>> action) {
        Optional<CustomPacketPayload.Type<?>> type = PacketRegistry.typeForId(ResourceLocation.tryParse(payloadId));
        if (type.isEmpty()) {
            NpcAssembler.LOGGER.warn("Dropping split packet of unknown type {}", payloadId);
            return;
        }
        action.accept(type.get());
    }

    @SuppressWarnings("unchecked")
    private static void encode(NpcPacket packet, RegistryFriendlyByteBuf buffer) {
        PacketRegistry.codecForType(packet.type()).encode(buffer, packet);
    }

    @SuppressWarnings("unchecked")
    private static NpcPacket decode(CustomPacketPayload.Type<?> type, RegistryFriendlyByteBuf buffer) {
        return PacketRegistry.codecForType(type).decode(buffer);
    }

    private enum Side {
        TO_SERVER, TO_PLAYER
    }

    private static final class Assembly {
        private final byte[][] chunks;
        private int received;

        Assembly(int parts) {
            this.chunks = new byte[parts][];
        }

        boolean add(int index, byte[] data) {
            if (index < 0 || index >= chunks.length || chunks[index] != null) {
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
