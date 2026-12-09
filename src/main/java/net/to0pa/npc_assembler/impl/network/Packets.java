package net.to0pa.npc_assembler.impl.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.impl.network.clientbound.*;
import net.to0pa.npc_assembler.impl.network.serverbound.*;
import org.jetbrains.annotations.ApiStatus;

import java.io.*;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

@ApiStatus.Internal
public final class Packets {
    private Packets() {}

    public static byte[] compress(CompoundTag tag) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(bytes))) {
            NbtIo.write(tag, out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    public static CompoundTag decompress(byte[] data) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(
                new GZIPInputStream(new ByteArrayInputStream(data))))) {
            //? if >=1.21 {
            return NbtIo.read(in, NbtAccounter.create(8L << 20));
            //?} else {
            /*return NbtIo.read(in, new NbtAccounter(8L << 20));
             *///?}
        }
    }

    // Loads the packet classes so each registers itself (see PacketRegistry).
    public static void init() {
        List<CustomPacketPayload.Type<?>> types = List.of(ClientboundOpenEditor.TYPE, ClientboundShowDialog.TYPE,
                ClientboundCloseDialog.TYPE, ClientboundSpawnParticles.TYPE, ClientboundItemPopup.TYPE,
                ClientboundLargePart.TYPE, ClientboundNpcLook.TYPE, ClientboundSyncSoundPacks.TYPE, ClientboundSyncThemes.TYPE,
                ServerboundProgram.TYPE, ServerboundRemoveNpc.TYPE, ServerboundChooseAnswer.TYPE,
                ServerboundExitDialog.TYPE, ServerboundLargePart.TYPE, ServerboundSetWandMode.TYPE,
                ServerboundPickPosition.TYPE);
        NpcAssembler.LOGGER.debug("Registered {} packets", types.size());
    }
}
