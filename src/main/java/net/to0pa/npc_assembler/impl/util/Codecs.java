package net.to0pa.npc_assembler.impl.util;

import com.mojang.serialization.Codec;
import net.minecraft.Util;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

// Shared codecs. 2D positions encode as [x, y] int lists, like vanilla's 3D vector codecs.
@ApiStatus.Internal
public final class Codecs {
    public static final Codec<int[]> POS2_CODEC = Codec.INT.listOf().comapFlatMap(
            list -> Util.fixedSize(list, 2).map(pair -> new int[]{pair.get(0), pair.get(1)}),
            pos -> List.of(pos[0], pos[1]));

    private Codecs() {}
}
