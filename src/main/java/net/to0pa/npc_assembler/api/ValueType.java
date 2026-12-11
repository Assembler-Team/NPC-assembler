package net.to0pa.npc_assembler.api;

import org.jspecify.annotations.Nullable;

import java.util.function.Function;

/**
 * The kind of value an external setting takes and a {@link ValueBlock} gives (a number, true/false, ...).
 * A value block fits in a setting's hole only when both use the same type (compared by identity).
 * Addons make their own with {@code new ValueType<>("mymod:color")}.
 */
public final class ValueType<T> {
    public static final ValueType<Double> NUMBER = new ValueType<>("number");
    public static final ValueType<Boolean> BOOLEAN = new ValueType<>("boolean");
    public static final ValueType<String> TEXT = new ValueType<>("text");

    private final String name;
    private @Nullable Function<T, ? extends ValueBlock<T>> blockMaker;

    public ValueType(String name) {
        this.name = name;
    }

    /**
     * The value block made when a setting of this type is turned external, holding the setting's value.
     */
    public void setValueBlock(Function<T, ? extends ValueBlock<T>> maker) {
        this.blockMaker = maker;
    }

    /**
     * A value block holding {@code value}, or null when this type has none (see {@link #setValueBlock}).
     */
    public @Nullable ValueBlock<T> makeBlock(T value) {
        return blockMaker == null ? null : blockMaker.apply(value);
    }

    public String name() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
