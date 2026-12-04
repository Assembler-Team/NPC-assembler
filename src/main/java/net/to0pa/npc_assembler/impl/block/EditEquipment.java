package net.to0pa.npc_assembler.impl.block;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.to0pa.npc_assembler.api.BlockContext;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import org.jetbrains.annotations.ApiStatus;

// Changes what the NPC wears. With #restoreAtEnd the old equipment comes back when the chat ends.
@ApiStatus.Internal
public final class EditEquipment extends Program {
    private static final String ORIGINAL_KEY = "npc_assembler:equipment_before_chat";

    public final Equipment equipment;
    public boolean restoreAtEnd;

    public EditEquipment(String id, Equipment equipment, boolean restoreAtEnd) {
        super(id);
        this.equipment = equipment;
        this.restoreAtEnd = restoreAtEnd;
    }

    public static EditEquipment createDefault() {
        return new EditEquipment(null, new Equipment(), false);
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.EDIT_EQUIPMENT;
    }

    @Override
    public BlockResult run(BlockContext context) {
        Entity npc = context.npc();
        if (npc instanceof LivingEntity living) {
            if (restoreAtEnd || context.isTest()) {
                context.data(ORIGINAL_KEY, () -> restoreWhenChatEnds(context, living));
            }
            equipment.applyTo(living);
        }
        return BlockResult.next();
    }

    private static Equipment restoreWhenChatEnds(BlockContext context, LivingEntity npc) {
        Equipment original = Equipment.of(npc);
        context.onEnd(() -> original.applyTo(npc));
        return original;
    }

    @Override
    protected void write(ValueOutput output) {
        output.store("equipment", Equipment.CODEC, equipment);
        if (restoreAtEnd) {
            output.putBoolean("restore_at_end", true);
        }
    }

    static EditEquipment read(String id, ValueInput input) {
        return new EditEquipment(id, input.read("equipment", Equipment.CODEC).orElseGet(Equipment::new),
                input.getBooleanOr("restore_at_end", false));
    }

    @Override
    public EditEquipment copy() {
        return new EditEquipment(id, equipment.copy(), restoreAtEnd);
    }
}
