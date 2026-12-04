package net.to0pa.npc_assembler.impl.block;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.ApiStatus;

import java.util.Locale;
import java.util.function.IntFunction;

@ApiStatus.Internal
public enum ShortcutKey implements StringRepresentable {
    NONE,
    USE,
    JUMP,
    SNEAK,
    ALT;

    private static final IntFunction<ShortcutKey> BY_ID = ByIdMap.continuous(ShortcutKey::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP);
    public static final StreamCodec<ByteBuf, ShortcutKey> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, ShortcutKey::ordinal);
    public static final Codec<ShortcutKey> CODEC = StringRepresentable.fromEnum(ShortcutKey::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "npc_assembler.shortcut." + getSerializedName();
    }
}
