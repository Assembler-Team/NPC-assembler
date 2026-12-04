package net.to0pa.npc_assembler.impl.npc;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.to0pa.npc_assembler.impl.backport.mannequin.Mannequin;
import net.to0pa.npc_assembler.impl.block.MannequinPose;
import net.to0pa.npc_assembler.impl.block.NpcInfo;
import org.jetbrains.annotations.ApiStatus;

// Reads/sets a mannequin NPC's skin and pose through its own saved data (like /data merge).
@ApiStatus.Internal
public final class MannequinSettings {
    private static final String PROFILE = "profile";

    private MannequinSettings() {}

    public static void fill(Mannequin mannequin, NpcInfo info) {
        info.mannequinSkin = skinName(mannequin.saveWithoutId(new CompoundTag()));
        info.mannequinPose = MannequinPose.of(mannequin.getPose());
        info.hasMannequin = true;
    }

    public static void apply(Mannequin mannequin, NpcInfo info) {
        mannequin.setPose(info.mannequinPose.pose());
        String skin = info.mannequinSkin.trim();
        CompoundTag data = mannequin.saveWithoutId(new CompoundTag());
        if (skin.isEmpty() || skin.equals(skinName(data))) {
            return;
        }
        // a name-only profile: the client looks up that player's skin
        CompoundTag profile = new CompoundTag();
        profile.putString("name", skin);
        data.put(PROFILE, profile);
        mannequin.load(data);
    }

    // The saved skin profile's player name ("name" from 1.20.5, "Name" before), or empty.
    private static String skinName(CompoundTag data) {
        if (data.contains(PROFILE, Tag.TAG_STRING)) {
            return data.getString(PROFILE);
        }
        CompoundTag profile = data.getCompound(PROFILE);
        return profile.contains("name", Tag.TAG_STRING) ? profile.getString("name") : profile.getString("Name");
    }
}
