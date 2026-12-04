package net.to0pa.npc_assembler.impl.network.clientbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import net.to0pa.npc_assembler.impl.network.PacketRegistry;
import org.jetbrains.annotations.ApiStatus;

// Closes the dialog box. Paused resumes the program later, cinematic only hides the box.
@ApiStatus.Internal
public record ClientboundCloseDialog(boolean paused, boolean cinematic) implements NpcPacket {
    public ClientboundCloseDialog(boolean paused) {
        this(paused, false);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundCloseDialog> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ClientboundCloseDialog::paused,
            ByteBufCodecs.BOOL, ClientboundCloseDialog::cinematic,
            ClientboundCloseDialog::new);
    // the client-side handler is registered from client-only code (ClientPacketHandler.init), not here
    public static final CustomPacketPayload.Type<ClientboundCloseDialog> TYPE = PacketRegistry.registerClientbound(ClientboundCloseDialog.class, new CustomPacketPayload.Type<>(NpcAssembler.id("close_dialog")), STREAM_CODEC);

    @Override
    public CustomPacketPayload.Type<ClientboundCloseDialog> type() {
        return TYPE;
    }
}
