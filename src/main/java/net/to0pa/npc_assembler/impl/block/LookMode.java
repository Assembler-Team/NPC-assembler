package net.to0pa.npc_assembler.impl.block;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.ApiStatus;

import java.util.Locale;

@ApiStatus.Internal
public enum LookMode implements StringRepresentable {
    NONE,
    HEAD,
    FULL;

    public static final Codec<LookMode> CODEC = StringRepresentable.fromEnum(LookMode::values);
    public static final StreamCodec<ByteBuf, LookMode> STREAM_CODEC = ByteBufCodecs.idMapper(LookMode::byOrdinal, LookMode::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "npc_assembler.look." + getSerializedName();
    }

    public static LookMode byOrdinal(int ordinal) {
        LookMode[] modes = values();
        return ordinal >= 0 && ordinal < modes.length ? modes[ordinal] : HEAD;
    }
}
