package net.to0pa.npc_assembler.impl.network.clientbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.to0pa.npc_assembler.impl.block.ShortcutKey;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public record AnswerView(String text, ShortcutKey key) {
    public static final StreamCodec<RegistryFriendlyByteBuf, AnswerView> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, AnswerView::text,
            ShortcutKey.STREAM_CODEC, AnswerView::key,
            AnswerView::new);
}
