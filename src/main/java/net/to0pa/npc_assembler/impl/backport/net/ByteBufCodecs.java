//? if <1.20.5 {
/*package net.to0pa.npc_assembler.impl.backport.net;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

// Backport of 1.20.5+'s ByteBufCodecs (only the parts this mod uses). Disabled by Stonecutter on
// versions that ship the real class.
@ApiStatus.Internal
public final class ByteBufCodecs {
    public static final StreamCodec<FriendlyByteBuf, Boolean> BOOL = StreamCodec.of((buf, value) -> buf.writeBoolean(value), FriendlyByteBuf::readBoolean);
    public static final StreamCodec<FriendlyByteBuf, Integer> INT = StreamCodec.of((buf, value) -> buf.writeInt(value), FriendlyByteBuf::readInt);
    public static final StreamCodec<FriendlyByteBuf, Integer> VAR_INT = StreamCodec.of((buf, value) -> buf.writeVarInt(value), FriendlyByteBuf::readVarInt);
    public static final StreamCodec<FriendlyByteBuf, Float> FLOAT = StreamCodec.of((buf, value) -> buf.writeFloat(value), FriendlyByteBuf::readFloat);
    public static final StreamCodec<FriendlyByteBuf, Double> DOUBLE = StreamCodec.of((buf, value) -> buf.writeDouble(value), FriendlyByteBuf::readDouble);
    public static final StreamCodec<FriendlyByteBuf, String> STRING_UTF8 = stringUtf8(32767);
    public static final StreamCodec<FriendlyByteBuf, byte[]> BYTE_ARRAY = byteArray(32767);
    public static final StreamCodec<FriendlyByteBuf, CompoundTag> COMPOUND_TAG = StreamCodec.of(
            (buf, value) -> buf.writeNbt(value),
            buf -> {
                CompoundTag tag = buf.readNbt();
                return tag == null ? new CompoundTag() : tag;
            });

    private ByteBufCodecs() { }

    public static StreamCodec<FriendlyByteBuf, byte[]> byteArray(int maxSize) {
        return StreamCodec.of((buf, value) -> buf.writeByteArray(value), buf -> buf.readByteArray(maxSize));
    }

    public static StreamCodec<FriendlyByteBuf, String> stringUtf8(int maxSize) {
        return StreamCodec.of((buf, value) -> buf.writeUtf(value, maxSize), buf -> buf.readUtf(maxSize));
    }

    // Enum-over-varint, like vanilla's idMapper (used e.g. for parrot variants). On 1.20.1 the buf
    // is always a FriendlyByteBuf, which is where the varint methods live.
    public static <T> StreamCodec<ByteBuf, T> idMapper(IntFunction<T> fromId, ToIntFunction<T> toId) {
        return StreamCodec.of(
                (buf, value) -> ((FriendlyByteBuf) buf).writeVarInt(toId.applyAsInt(value)),
                buf -> fromId.apply(((FriendlyByteBuf) buf).readVarInt()));
    }

    // ResourceLocation.STREAM_CODEC, which vanilla only ships on 1.20.5+ (see the string
    // replacement in stonecutter.gradle.kts that maps this field to the vanilla one there)
    @SuppressWarnings("removal")
    public static final StreamCodec<ByteBuf, ResourceLocation> RESOURCE_LOCATION = StreamCodec.of(
            (buf, id) -> ((FriendlyByteBuf) buf).writeUtf(id.toString()),
            buf -> new ResourceLocation(((FriendlyByteBuf) buf).readUtf()));

    // A codec for a codec-serialized value, bridged through NBT (the registries are not needed for that).
    public static <T> StreamCodec<RegistryFriendlyByteBuf, T> fromCodecWithRegistries(Codec<T> codec) {
        return StreamCodec.of(
                (buf, value) -> buf.writeNbt((CompoundTag) codec.encodeStart(NbtOps.INSTANCE, value)
                        .result().orElseThrow(() -> new IllegalStateException("Could not encode packet value"))),
                buf -> codec.parse(NbtOps.INSTANCE, buf.readNbt())
                        .result().orElseThrow(() -> new IllegalStateException("Could not decode packet value")));
    }

    public static <B extends FriendlyByteBuf, V, C extends Collection<V>> StreamCodec<B, C> collection(IntFunction<C> factory,
                                                                                               StreamCodec<? super B, V> codec) {
        return StreamCodec.of((buf, values) -> {
            buf.writeVarInt(values.size());
            for (V value : values) {
                codec.encode(buf, value);
            }
        }, buf -> {
            int size = buf.readVarInt();
            C result = factory.apply(size);
            for (int i = 0; i < size; i++) {
                result.add(codec.decode(buf));
            }
            return result;
        });
    }

    public static <B extends FriendlyByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list() {
        return codec -> collection(ArrayList::new, codec);
    }
}
*///?}
