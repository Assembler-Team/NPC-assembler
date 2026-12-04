package net.to0pa.npc_assembler.impl.block;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Pose;
import org.jetbrains.annotations.ApiStatus;

import java.util.Arrays;
import java.util.Locale;

@ApiStatus.Internal
public enum MannequinPose implements StringRepresentable {
    STANDING(Pose.STANDING),
    CROUCHING(Pose.CROUCHING),
    SWIMMING(Pose.SWIMMING),
    FALL_FLYING(Pose.FALL_FLYING),
    SLEEPING(Pose.SLEEPING);

    public static final Codec<MannequinPose> CODEC = StringRepresentable.fromEnum(MannequinPose::values);

    private final Pose pose;

    MannequinPose(Pose pose) {
        this.pose = pose;
    }

    public Pose pose() {
        return pose;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "npc_assembler.mannequin_pose." + getSerializedName();
    }

    public static MannequinPose of(Pose pose) {
        return Arrays.stream(values()).filter(value -> value.pose == pose).findFirst().orElse(STANDING);
    }
}
