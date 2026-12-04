package net.to0pa.npc_assembler.impl.block;

import net.minecraft.network.chat.Component;
import net.to0pa.npc_assembler.api.*;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import net.to0pa.npc_assembler.impl.network.clientbound.ClientboundItemPopup;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;

// Gives items a limited number of times. Outputs: given, already claimed (hidden without a limit).
// Items that don't fit drop at the player's feet.
@ApiStatus.Internal
public final class Reward extends Program {
    public enum Output implements BlockOutput {
        GIVEN, CLAIMED;

        @Override
        public int index() {
            return ordinal();
        }
    }

    private static final String[] LABELS = {"reward_given", "reward_claimed"};
    private static final String[] KEYS = {"given", "claimed"};

    public ItemSpec item;
    public UseLimit limit;
    public final List<List<Program>> branches = new ArrayList<>(List.of(new ArrayList<>(), new ArrayList<>()));

    public Reward(String id, ItemSpec item, UseLimit limit) {
        super(id);
        this.item = item;
        this.limit = limit;
    }

    public static Reward createDefault() {
        return new Reward(null, new ItemSpec("minecraft:diamond", 0, null), new UseLimit(1, UseLimit.Scope.PER_PLAYER));
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.REWARD;
    }

    @Override
    protected boolean needsId() {
        // the use counters are stored under the block's id
        return limit.max > 0;
    }

    @Override
    public int branchCount() {
        return limit.max > 0 ? 2 : 1;
    }

    @Override
    protected int savedBranchCount() {
        return 2;
    }

    @Override
    public List<Program> branch(int index) {
        return branches.get(index);
    }

    @Override
    public String branchKey(int index) {
        return KEYS[index];
    }

    @Override
    public Component branchLabel(int index) {
        return Component.translatable("npc_assembler.editor.branch." + LABELS[index]);
    }

    @Override
    public BlockResult run(BlockContext context) {
        if (limit.reached(context, id)) {
            return BlockResult.branch(Output.CLAIMED);
        }
        item.giveTo(context.player());
        ClientboundItemPopup.send(context.player(), ClientboundItemPopup.Kind.GIFT, item);
        context.addUse(id);
        return BlockResult.branch(Output.GIVEN);
    }

    @Override
    protected void write(ValueOutput output) {
        output.store("item", ItemSpec.CODEC, item);
        limit.write(output);
        writeBranches(output);
    }

    static Reward read(String id, ValueInput input) {
        Reward block = new Reward(id, input.read("item", ItemSpec.CODEC).orElseGet(ItemSpec::createDefault),
                UseLimit.read(input, 0));
        block.readBranches(input);
        return block;
    }

    @Override
    public Reward copy() {
        Reward copy = new Reward(id, item.copy(), limit.copy());
        for (int i = 0; i < branches.size(); i++) {
            copy.branches.get(i).addAll(copyList(branches.get(i)));
        }
        return copy;
    }
}
