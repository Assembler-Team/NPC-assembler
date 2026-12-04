package net.to0pa.npc_assembler.client.impl;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.MutableComponent;
import net.to0pa.npc_assembler.impl.util.KeyText;
import org.jetbrains.annotations.ApiStatus;

// Client-side key pictures for [key] tokens in the npc_assembler:keys font (glyphs live in the common KeyText).
@ApiStatus.Internal
public final class KeyIcons {
    private KeyIcons() {}

    public static MutableComponent icon(String key) {
        return KeyText.icon(key);
    }

    public static MutableComponent icon(KeyMapping mapping) {
        InputConstants.Key key = InputConstants.getKey(mapping.saveString());
        if (key.getType() == InputConstants.Type.MOUSE) {
            switch (key.getValue()) {
                case 0 -> {
                    return icon("mouse_left");
                }
                case 1 -> {
                    return icon("mouse_right");
                }
                case 2 -> {
                    return icon("mouse_middle");
                }
                default -> {}
            }
        }
        return mapping.getTranslatedKeyMessage().copy();
    }

    public static MutableComponent translate(String translationKey, Object... args) {
        return KeyText.translate(translationKey, args);
    }

    public static MutableComponent replace(String text) {
        return KeyText.replace(text);
    }
}
