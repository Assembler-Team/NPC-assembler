package net.to0pa.npc_assembler.impl.attachment;

import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceLocation;
import net.to0pa.npc_assembler.Platform;
import org.jetbrains.annotations.ApiStatus;

// Creates entity data attachments (see Attachment). Create them in static fields during init, before registries freeze.
@ApiStatus.Internal
public final class Attachments {
    private Attachments() {}

    public static <T> Attachment<T> persistent(ResourceLocation id, Codec<T> codec) {
        return Platform.INSTANCE.createAttachment(id, codec);
    }
}
