package net.to0pa.npc_assembler.impl.network.clientbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.block.NpcInfo;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import net.to0pa.npc_assembler.impl.network.PacketCodecs;
import net.to0pa.npc_assembler.impl.network.PacketRegistry;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

// Shows a dialog step: sequence, NPC id (-1 if none), info, pages, answers.
@ApiStatus.Internal
public record ClientboundShowDialog(int sequence, int entityId, NpcInfo info, List<String> pages,
                                    List<AnswerView> answers, boolean more) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundShowDialog> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ClientboundShowDialog::sequence,
            ByteBufCodecs.VAR_INT, ClientboundShowDialog::entityId,
            PacketCodecs.fromCodecWithRegistries(NpcInfo.CODEC), ClientboundShowDialog::info,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), ClientboundShowDialog::pages,
            AnswerView.STREAM_CODEC.apply(ByteBufCodecs.list()), ClientboundShowDialog::answers,
            ByteBufCodecs.BOOL, ClientboundShowDialog::more,
            ClientboundShowDialog::new);
    // the client-side handler is registered from client-only code (ClientPacketHandler.init), not here
    public static final CustomPacketPayload.Type<ClientboundShowDialog> TYPE = PacketRegistry.registerLargeClientbound(ClientboundShowDialog.class, new CustomPacketPayload.Type<>(NpcAssembler.id("show_dialog")), STREAM_CODEC,
            PacketCodecs.MAX_LARGE_PACKET_SIZE);

    @Override
    public CustomPacketPayload.Type<ClientboundShowDialog> type() {
        return TYPE;
    }
}
