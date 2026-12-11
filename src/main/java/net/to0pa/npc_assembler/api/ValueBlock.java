package net.to0pa.npc_assembler.api;

import org.jspecify.annotations.Nullable;

/**
 * A block that gives a value instead of running: it goes in the hole of an external setting
 * (see {@link ExternalSetting}), or lies loose on the canvas. Nothing can be attached under it.
 */
public abstract class ValueBlock<T> extends Program {
    protected ValueBlock(String id) {
        super(id);
    }

    public abstract ValueType<T> valueType();

    /**
     * The value, read when the block holding it runs. {@code context} is null outside a running program.
     */
    public abstract T value(@Nullable BlockContext context);

    @Override
    public boolean isCap() {
        return true;
    }

    @Override
    public abstract ValueBlock<T> copy();
}
