package net.to0pa.npc_assembler.impl.network.serverbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.item.WandMode;
import net.to0pa.npc_assembler.impl.network.NpcPacket;
import net.to0pa.npc_assembler.impl.network.PacketRegistry;
import net.to0pa.npc_assembler.impl.server.ServerPacketHandler;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public record ServerboundSetWandMode(WandMode mode) implements NpcPacket {
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundSetWandMode> STREAM_CODEC = StreamCodec.composite(
            WandMode.STREAM_CODEC, ServerboundSetWandMode::mode, ServerboundSetWandMode::new);
    public static final CustomPacketPayload.Type<ServerboundSetWandMode> TYPE = PacketRegistry.registerServerbound(ServerboundSetWandMode.class,
            new CustomPacketPayload.Type<>(NpcAssembler.id("set_wand_mode")), STREAM_CODEC, ServerPacketHandler::setWandMode);

    @Override
    public CustomPacketPayload.Type<ServerboundSetWandMode> type() {
        return TYPE;
    }
}
