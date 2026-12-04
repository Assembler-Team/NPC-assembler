package net.to0pa.npc_assembler.impl.network.clientbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.network.LargePayloads;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import net.to0pa.npc_assembler.impl.network.PacketRegistry;
import org.jetbrains.annotations.ApiStatus;

// One chunk of a split S2C packet (see LargePayloads).
@ApiStatus.Internal
public record ClientboundLargePart(String payloadId, int part, int parts, byte[] data) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundLargePart> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ClientboundLargePart::payloadId,
            ByteBufCodecs.VAR_INT, ClientboundLargePart::part,
            ByteBufCodecs.VAR_INT, ClientboundLargePart::parts,
            ByteBufCodecs.byteArray(LargePayloads.MAX_PART), ClientboundLargePart::data,
            ClientboundLargePart::new);
    // the client-side handler is registered from client-only code (ClientPacketHandler.init), not here
    public static final CustomPacketPayload.Type<ClientboundLargePart> TYPE = PacketRegistry.registerClientbound(ClientboundLargePart.class,
            new CustomPacketPayload.Type<>(NpcAssembler.id("large_part_s2c")), STREAM_CODEC);

    @Override
    public CustomPacketPayload.Type<ClientboundLargePart> type() {
        return TYPE;
    }
}
