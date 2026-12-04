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

@ApiStatus.Internal
public record ServerboundRemoveNpc(int entityId) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundRemoveNpc> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ServerboundRemoveNpc::entityId, ServerboundRemoveNpc::new);
    public static final CustomPacketPayload.Type<ServerboundRemoveNpc> TYPE = PacketRegistry.registerServerbound(ServerboundRemoveNpc.class,
            new CustomPacketPayload.Type<>(NpcAssembler.id("remove_npc")), STREAM_CODEC, ServerPacketHandler::removeNpc);

    @Override
    public CustomPacketPayload.Type<ServerboundRemoveNpc> type() {
        return TYPE;
    }
}
