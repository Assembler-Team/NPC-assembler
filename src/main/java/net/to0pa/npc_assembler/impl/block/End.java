package net.to0pa.npc_assembler.impl.block;

import net.to0pa.npc_assembler.api.BlockContext;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class End extends Program {
    public End(String id) {
        super(id);
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.END;
    }

    @Override
    protected void write(ValueOutput output) {}

    @Override
    public End copy() {
        return new End(id);
    }

    @Override
    public BlockResult run(BlockContext context) {
        return BlockResult.end();
    }

}
