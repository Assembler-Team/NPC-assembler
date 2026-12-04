package net.to0pa.npc_assembler.impl.block;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.ApiStatus;

import java.util.Locale;

@ApiStatus.Internal
public enum NameDisplay implements StringRepresentable {
    NONE,
    // Shown while the crosshair is on the entity (vanilla name tag behavior).
    HOVER,
    ALWAYS;

    public static final Codec<NameDisplay> CODEC = StringRepresentable.fromEnum(NameDisplay::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "npc_assembler.name_display." + getSerializedName();
    }
}
