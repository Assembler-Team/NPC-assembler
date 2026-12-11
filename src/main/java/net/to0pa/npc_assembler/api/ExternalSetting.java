package net.to0pa.npc_assembler.api;

import org.jspecify.annotations.Nullable;

/**
 * A setting of a block that can be turned external with the coin button in its settings panel. An
 * external setting gets a hole on the block that takes a {@link ValueBlock} of {@link #type}. Settings
 * with the same {@link #line} share one line on the block (and one coin, which turns them all external);
 * the line shows the first one's {@link #translationKey}. A block lists its settings in
 * {@link Program#externalSettings()} and reads them with {@link Program#valueOf}.
 *
 * @param key             the name the setting is saved under in the block's {@code external} compound
 * @param translationKey  the text shown on the block's line, in front of the holes
 * @param type            the values the hole takes
 * @param line            settings with the same line are shown on one line, their holes side by side
 * @param argument        null, or a value for the {@code %s} in the line's text (e.g. a page number)
 */
public record ExternalSetting<T>(String key, String translationKey, ValueType<T> type, String line, @Nullable String argument) {
    /**
     * A setting on its own line.
     */
    public ExternalSetting(String key, String translationKey, ValueType<T> type) {
        this(key, translationKey, type, key, null);
    }

    public ExternalSetting(String key, String translationKey, ValueType<T> type, String line) {
        this(key, translationKey, type, line, null);
    }
}
