package net.to0pa.npc_assembler.impl.network.serverbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import net.to0pa.npc_assembler.impl.network.PacketRegistry;
import net.to0pa.npc_assembler.impl.server.ServerPacketHandler;
import org.jetbrains.annotations.ApiStatus;

/**
 * The editor's "Choose position" mode: start = true when it begins (the server remembers where the player stands),
 * start = false when it ends (the server teleports the player back there).
 */
@ApiStatus.Internal
public record ServerboundPickPosition(boolean start) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundPickPosition> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ServerboundPickPosition::start, ServerboundPickPosition::new);
    public static final CustomPacketPayload.Type<ServerboundPickPosition> TYPE = PacketRegistry.registerServerbound(ServerboundPickPosition.class,
            new CustomPacketPayload.Type<>(NpcAssembler.id("pick_position")), STREAM_CODEC, ServerPacketHandler::pickPosition);

    @Override
    public CustomPacketPayload.Type<ServerboundPickPosition> type() {
        return TYPE;
    }
}
