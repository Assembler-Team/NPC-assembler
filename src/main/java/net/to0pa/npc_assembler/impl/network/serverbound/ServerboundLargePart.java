package net.to0pa.npc_assembler.impl.network.serverbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.network.LargePayloads;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import net.to0pa.npc_assembler.impl.network.PacketRegistry;
import org.jetbrains.annotations.ApiStatus;

// One chunk of a split C2S packet (see LargePayloads).
@ApiStatus.Internal
public record ServerboundLargePart(String payloadId, int part, int parts, byte[] data) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundLargePart> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ServerboundLargePart::payloadId,
            ByteBufCodecs.VAR_INT, ServerboundLargePart::part,
            ByteBufCodecs.VAR_INT, ServerboundLargePart::parts,
            ByteBufCodecs.byteArray(LargePayloads.MAX_PART), ServerboundLargePart::data,
            ServerboundLargePart::new);
    public static final CustomPacketPayload.Type<ServerboundLargePart> TYPE = PacketRegistry.registerServerbound(ServerboundLargePart.class,
            new CustomPacketPayload.Type<>(NpcAssembler.id("large_part_c2s")), STREAM_CODEC, LargePayloads::onServerboundPart);

    @Override
    public CustomPacketPayload.Type<ServerboundLargePart> type() {
        return TYPE;
    }
}
