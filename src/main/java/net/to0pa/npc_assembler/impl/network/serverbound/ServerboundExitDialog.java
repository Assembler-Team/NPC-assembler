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

// Sent when the player leaves the dialog early. The server honors it only when the NPC allows exiting.
@ApiStatus.Internal
public record ServerboundExitDialog(int sequence) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundExitDialog> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ServerboundExitDialog::sequence, ServerboundExitDialog::new);
    public static final CustomPacketPayload.Type<ServerboundExitDialog> TYPE = PacketRegistry.registerServerbound(ServerboundExitDialog.class,
            new CustomPacketPayload.Type<>(NpcAssembler.id("exit_dialog")), STREAM_CODEC, ServerPacketHandler::exitDialog);

    @Override
    public CustomPacketPayload.Type<ServerboundExitDialog> type() {
        return TYPE;
    }
}
