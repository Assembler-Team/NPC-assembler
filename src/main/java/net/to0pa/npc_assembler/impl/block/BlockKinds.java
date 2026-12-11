package net.to0pa.npc_assembler.impl.block;

import net.minecraft.core.Registry;
import net.to0pa.npc_assembler.NpcAssembler;
import net.to0pa.npc_assembler.api.BlockCategory;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.NpcAssemblerRegistries;
import net.to0pa.npc_assembler.api.ValueType;
import net.to0pa.npc_assembler.api.Program;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import org.jetbrains.annotations.ApiStatus;

import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

// Every built-in block type, registered into NpcAssemblerRegistries#BLOCK_KINDS on class load.
@ApiStatus.Internal
public final class BlockKinds {
    public static final BlockKind DIALOG = builtin("dialog", Dialog::read, Dialog::createDefault, BlockCategories.BASIC);
    public static final BlockKind TRADE = builtin("trade", Trade::read, Trade::createDefault, BlockCategories.BASIC);
    public static final BlockKind END = builtin("end", (id, input) -> new End(id), () -> new End(null), BlockCategories.BASIC, BlockKind.Builder::cap);
    public static final BlockKind GOTO = builtin("goto", Goto::read, () -> new Goto(null, ""), BlockCategories.ADVANCED, BlockKind.Builder::cap);
    public static final BlockKind ITEM_REQUEST = builtin("item_request", ItemRequest::read, ItemRequest::createDefault, BlockCategories.ADVANCED);
    public static final BlockKind REWARD = builtin("reward", Reward::read, Reward::createDefault, BlockCategories.ADVANCED);
    public static final BlockKind COMMAND = builtin("command", Command::read, Command::createDefault, BlockCategories.ADVANCED);
    public static final BlockKind WALK = builtin("walk", Walk::read, Walk::createDefault, BlockCategories.BASIC);
    public static final BlockKind WAIT = builtin("wait", Wait::read, Wait::createDefault, BlockCategories.BASIC);
    public static final BlockKind SOUND = builtin("sound", Sound::read, Sound::createDefault, BlockCategories.ADVANCED);
    public static final BlockKind PARTICLE = builtin("particle", Particle::read, Particle::createDefault, BlockCategories.ADVANCED);
    public static final BlockKind EDIT_EQUIPMENT = builtin("edit_equipment", EditEquipment::read, EditEquipment::createDefault, BlockCategories.BASIC);
    public static final BlockKind EDIT_DATA = builtin("edit_data", EditData::read, EditData::createDefault, BlockCategories.DATA);
    public static final BlockKind DATA_CONDITION = builtin("data_condition", DataCondition::read, DataCondition::createDefault, BlockCategories.DATA);
    public static final BlockKind RANDOM_OUTPUT = builtin("random_output", RandomOutput::read, RandomOutput::createDefault, BlockCategories.ADVANCED);
    public static final BlockKind WORLD_INTERACTION = builtin("world_interaction", WorldInteraction::read, WorldInteraction::createDefault, BlockCategories.WORLD);
    public static final BlockKind PLACE_BLOCK = builtin("place_block", PlaceBlock::read, PlaceBlock::createDefault, BlockCategories.WORLD);
    public static final BlockKind DESTROY_BLOCK = builtin("destroy_block", DestroyBlock::read, DestroyBlock::createDefault, BlockCategories.WORLD);
    public static final BlockKind NUMBER_VALUE = builtin("number_value", NumberValue::read, NumberValue::createDefault, BlockCategories.VALUES);
    public static final BlockKind TIME_UNIT_VALUE = builtin("time_unit_value", TimeUnitValue::read, TimeUnitValue::createDefault, BlockCategories.VALUES);
    public static final BlockKind BOOLEAN_VALUE = builtin("boolean_value", BooleanValue::read, BooleanValue::createDefault, BlockCategories.VALUES);
    public static final BlockKind TEXT_VALUE = builtin("text_value", TextValue::read, TextValue::createDefault, BlockCategories.VALUES);
    public static final BlockKind BLOCK_VALUE = builtin("block_value", BlockValue::read, BlockValue::createDefault, BlockCategories.VALUES);
    public static final BlockKind ITEM_VALUE = builtin("item_value", ItemValue::read, ItemValue::createDefault, BlockCategories.VALUES);

    static {
        // what a setting turned external starts with in its hole: a value block holding the setting's value
        ValueType.NUMBER.setValueBlock(value -> new NumberValue(null, value));
        Wait.UNIT_VALUE.setValueBlock(value -> new TimeUnitValue(null, value));
        ValueType.BOOLEAN.setValueBlock(value -> new BooleanValue(null, value));
        ValueType.TEXT.setValueBlock(value -> new TextValue(null, value));
        BlockValue.TYPE.setValueBlock(value -> new BlockValue(null, value.copy()));
        ItemValue.TYPE.setValueBlock(value -> new ItemValue(null, value.copy()));
    }

    private BlockKinds() {}

    private static BlockKind builtin(String path, BiFunction<String, ValueInput, ? extends Program> reader,
                                     Supplier<? extends Program> factory, BlockCategory category) {
        return builtin(path, reader, factory, category, builder -> {
        });
    }

    private static BlockKind builtin(String path, BiFunction<String, ValueInput, ? extends Program> reader,
                                     Supplier<? extends Program> factory, BlockCategory category,
                                     Consumer<BlockKind.Builder> customize) {
        BlockKind.Builder builder = BlockKind.builder(reader, factory).category(category);
        customize.accept(builder);
        return Registry.register(NpcAssemblerRegistries.BLOCK_KINDS, NpcAssembler.id(path), builder.build());
    }

    public static void init() {}
}
