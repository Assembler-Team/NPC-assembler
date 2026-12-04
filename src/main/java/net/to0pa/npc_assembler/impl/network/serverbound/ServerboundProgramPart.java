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

// One part of a compressed program from the editor. Parts exist because a packet may not exceed 32 KB.
@ApiStatus.Internal
public record ServerboundProgramPart(boolean test, int entityId, int part, int parts,
                                     byte[] data) implements NpcPacket {
    public static final int PART_SIZE = 30000;
    public static final int MAX_PARTS = 128;

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundProgramPart> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ServerboundProgramPart::test,
            ByteBufCodecs.VAR_INT, ServerboundProgramPart::entityId,
            ByteBufCodecs.VAR_INT, ServerboundProgramPart::part,
            ByteBufCodecs.VAR_INT, ServerboundProgramPart::parts,
            ByteBufCodecs.byteArray(PART_SIZE), ServerboundProgramPart::data,
            ServerboundProgramPart::new);
    public static final CustomPacketPayload.Type<ServerboundProgramPart> TYPE = PacketRegistry.registerServerbound(ServerboundProgramPart.class,
            new CustomPacketPayload.Type<>(NpcAssembler.id("program_part")), STREAM_CODEC, ServerPacketHandler::programPart);

    // sending this packet is client-only: ClientPacketDistributor.sendProgram (client source set)

    @Override
    public CustomPacketPayload.Type<ServerboundProgramPart> type() {
        return TYPE;
    }
}
