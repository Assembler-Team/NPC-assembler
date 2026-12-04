package net.to0pa.npc_assembler.impl.network.clientbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import net.to0pa.npc_assembler.impl.network.PacketCodecs;
import net.to0pa.npc_assembler.impl.network.PacketRegistry;
import net.to0pa.npc_assembler.impl.theme.Themes;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

// Sends the server's themes (loaded from data packs) to the client, before a dialog session or the editor opens.
// The client resolves an NPC's theme from this list (Themes.of).
@ApiStatus.Internal
public record ClientboundSyncThemes(List<Themes.ThemeEntry> themes) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundSyncThemes> STREAM_CODEC =
            PacketCodecs.fromCodecWithRegistries(Themes.ThemeEntry.CODEC).apply(ByteBufCodecs.list())
                    .map(ClientboundSyncThemes::new, ClientboundSyncThemes::themes);
    // the client-side handler is registered from client-only code (ClientPacketHandler.init), not here
    public static final CustomPacketPayload.Type<ClientboundSyncThemes> TYPE = PacketRegistry.registerLargeClientbound(ClientboundSyncThemes.class, new CustomPacketPayload.Type<>(NpcAssembler.id("sync_themes")), STREAM_CODEC,
            PacketCodecs.MAX_LARGE_PACKET_SIZE);

    @Override
    public CustomPacketPayload.Type<ClientboundSyncThemes> type() {
        return TYPE;
    }
}
