package net.to0pa.npc_assembler.impl.block;

import net.minecraft.network.chat.Component;
import net.to0pa.npc_assembler.api.*;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import net.to0pa.npc_assembler.impl.network.clientbound.ClientboundItemPopup;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// Checks the player carries items (and can take them). Outputs: OK (given), not OK, already done.
@ApiStatus.Internal
public final class ItemRequest extends Program {
    public enum Output implements BlockOutput {
        OK, NOT_OK, DONE;

        @Override
        public int index() {
            return ordinal();
        }
    }

    private static final String[] LABELS = {"items_ok", "items_not_ok", "items_done"};
    private static final String[] KEYS = {"ok", "not_ok", "done"};

    public static final String DEFAULT_CONFIRM_TEXT = "Give ${amount} ${item}?";
    public static final String DEFAULT_CONFIRM_YES = "Yes";
    public static final String DEFAULT_CONFIRM_NO = "No";

    public ItemSpec item;
    public boolean consume;
    public UseLimit limit;
    public String confirmText;
    public String confirmYes;
    public String confirmNo;
    public final List<List<Program>> branches = new ArrayList<>(List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>()));

    public ItemRequest(String id, ItemSpec item, boolean consume, UseLimit limit) {
        super(id);
        this.item = item;
        this.consume = consume;
        this.limit = limit;
        this.confirmText = DEFAULT_CONFIRM_TEXT;
        this.confirmYes = DEFAULT_CONFIRM_YES;
        this.confirmNo = DEFAULT_CONFIRM_NO;
    }

    public static ItemRequest createDefault() {
        return new ItemRequest(null, new ItemSpec("minecraft:emerald", 5, null), true, new UseLimit(0, UseLimit.Scope.PER_PLAYER));
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.ITEM_REQUEST;
    }

    @Override
    protected boolean needsId() {
        // the use counters are stored under the block's id
        return limit.max > 0;
    }

    @Override
    public int branchCount() {
        return limit.max > 0 ? 3 : 2;
    }

    @Override
    protected int savedBranchCount() {
        return 3;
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
            return BlockResult.branch(Output.DONE);
        }
        if (item.countIn(context.player()) < item.count) {
            ClientboundItemPopup.send(context.player(), ClientboundItemPopup.Kind.MISSING, item);
            return BlockResult.branch(Output.NOT_OK);
        }
        ClientboundItemPopup.send(context.player(), ClientboundItemPopup.Kind.HAS_ITEMS, item);
        if (!consume) {
            context.addUse(id);
            return BlockResult.branch(Output.OK);
        }
        String name = item.name(context.level().registryAccess());
        String question = context.fillText(confirmText, Map.of("amount", Integer.toString(item.count), "item", name));
        return BlockResult.ask(question, List.of(context.fillText(confirmYes), context.fillText(confirmNo)), answer -> {
            // checked again: the items may have moved since the question was asked
            if (answer == 0 && !context.isFinished() && item.takeFrom(context.player())) {
                context.addUse(id);
                return BlockResult.branch(Output.OK);
            }
            if (answer == 0 && !context.isFinished()) {
                ClientboundItemPopup.send(context.player(), ClientboundItemPopup.Kind.MISSING, item);
            }
            return BlockResult.branch(Output.NOT_OK);
        });
    }

    @Override
    protected void write(ValueOutput output) {
        output.store("item", ItemSpec.CODEC, item);
        if (consume) {
            output.putBoolean("consume", true);
        }
        limit.write(output);
        if (!confirmText.equals(DEFAULT_CONFIRM_TEXT)) {
            output.putString("confirm_text", confirmText);
        }
        if (!confirmYes.equals(DEFAULT_CONFIRM_YES)) {
            output.putString("confirm_yes", confirmYes);
        }
        if (!confirmNo.equals(DEFAULT_CONFIRM_NO)) {
            output.putString("confirm_no", confirmNo);
        }
        // all three outputs, also Already done while it is hidden
        writeBranches(output);
    }

    static ItemRequest read(String id, ValueInput input) {
        ItemRequest block = new ItemRequest(id, input.read("item", ItemSpec.CODEC).orElseGet(ItemSpec::createDefault),
                input.getBooleanOr("consume", false),
                UseLimit.read(input, 0));
        block.confirmText = input.getStringOr("confirm_text", block.confirmText);
        block.confirmYes = input.getStringOr("confirm_yes", block.confirmYes);
        block.confirmNo = input.getStringOr("confirm_no", block.confirmNo);
        block.readBranches(input);
        return block;
    }

    @Override
    public ItemRequest copy() {
        ItemRequest copy = new ItemRequest(id, item.copy(), consume, limit.copy());
        copy.confirmText = confirmText;
        copy.confirmYes = confirmYes;
        copy.confirmNo = confirmNo;
        for (int i = 0; i < branches.size(); i++) {
            copy.branches.get(i).addAll(copyList(branches.get(i)));
        }
        return copy;
    }
}
