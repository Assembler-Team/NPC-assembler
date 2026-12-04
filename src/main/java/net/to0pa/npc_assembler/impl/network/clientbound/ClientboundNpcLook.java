package net.to0pa.npc_assembler.impl.network.clientbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.block.LookMode;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import net.to0pa.npc_assembler.impl.network.PacketRegistry;
import org.jetbrains.annotations.ApiStatus;

// Sent when a player starts seeing an NPC or its look mode changes.
@ApiStatus.Internal
public record ClientboundNpcLook(int entityId, LookMode lookMode) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundNpcLook> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ClientboundNpcLook::entityId,
            LookMode.STREAM_CODEC, ClientboundNpcLook::lookMode,
            ClientboundNpcLook::new);
    // the client-side handler is registered from client-only code (ClientPacketHandler.init), not here
    public static final CustomPacketPayload.Type<ClientboundNpcLook> TYPE = PacketRegistry.registerClientbound(ClientboundNpcLook.class, new CustomPacketPayload.Type<>(NpcAssembler.id("npc_look")), STREAM_CODEC);

    @Override
    public CustomPacketPayload.Type<ClientboundNpcLook> type() {
        return TYPE;
    }
}
