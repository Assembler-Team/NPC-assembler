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
public record ServerboundChooseAnswer(int sequence, int answer) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundChooseAnswer> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ServerboundChooseAnswer::sequence,
            ByteBufCodecs.VAR_INT, ServerboundChooseAnswer::answer,
            ServerboundChooseAnswer::new);
    public static final CustomPacketPayload.Type<ServerboundChooseAnswer> TYPE = PacketRegistry.registerServerbound(ServerboundChooseAnswer.class,
            new CustomPacketPayload.Type<>(NpcAssembler.id("choose_answer")), STREAM_CODEC, ServerPacketHandler::chooseAnswer);

    @Override
    public CustomPacketPayload.Type<ServerboundChooseAnswer> type() {
        return TYPE;
    }
}
