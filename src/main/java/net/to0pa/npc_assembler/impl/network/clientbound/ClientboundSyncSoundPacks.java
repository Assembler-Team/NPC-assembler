package net.to0pa.npc_assembler.impl.network.clientbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import net.to0pa.npc_assembler.impl.network.PacketCodecs;
import net.to0pa.npc_assembler.impl.network.PacketRegistry;
import net.to0pa.npc_assembler.impl.server.SoundPacks;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

// Sends the server's sound packs (loaded from data packs) to the client, before a dialog session or the editor opens.
// The client resolves an NPC's pack from this list.
@ApiStatus.Internal
public record ClientboundSyncSoundPacks(List<SoundPacks.SoundPack> soundPacks) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundSyncSoundPacks> STREAM_CODEC =
            PacketCodecs.fromCodecWithRegistries(SoundPacks.SoundPack.CODEC).apply(ByteBufCodecs.list())
                    .map(ClientboundSyncSoundPacks::new, ClientboundSyncSoundPacks::soundPacks);
    // the client-side handler is registered from client-only code, not here
    public static final CustomPacketPayload.Type<ClientboundSyncSoundPacks> TYPE = PacketRegistry.registerLargeClientbound(ClientboundSyncSoundPacks.class, new CustomPacketPayload.Type<>(NpcAssembler.id("sync_sound_packs")), STREAM_CODEC,
            PacketCodecs.MAX_LARGE_PACKET_SIZE);

    @Override
    public CustomPacketPayload.Type<ClientboundSyncSoundPacks> type() {
        return TYPE;
    }
}
