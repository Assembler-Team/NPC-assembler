package net.to0pa.npc_assembler.impl.block;

import net.to0pa.npc_assembler.api.ExternalSetting;
import net.to0pa.npc_assembler.api.ValueBlock;
import org.jetbrains.annotations.ApiStatus;

// A value block whose holes are inside it, side by side: [prefix] [hole] (symbol [hole]). Its holes (its external
// settings, one or two) are always there. Calculation and the comparisons have two holes and a symbol between them,
// Not has the word "not" then one hole.
@ApiStatus.Internal
public abstract class InlineValue<T> extends ValueBlock<T> {
    protected InlineValue(String id) {
        super(id);
    }

    // Makes the holes (call at the end of the constructor, once externalSettings() can answer).
    protected final void openHoles() {
        for (ExternalSetting<?> setting : externalSettings()) {
            setExternal(setting.key(), true);
        }
    }

    // the translation key of the text before the first hole, or null for none
    public String prefixKey() {
        return null;
    }

    // what is shown between the holes
    public String symbol() {
        return "";
    }
}
