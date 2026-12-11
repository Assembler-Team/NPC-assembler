package net.to0pa.npc_assembler.client.impl.editor;

import net.minecraft.network.chat.Component;
import net.to0pa.npc_assembler.api.NpcProgram;
import net.to0pa.npc_assembler.client.api.BlockEditor;
import net.to0pa.npc_assembler.client.api.BlockEditors;
import net.to0pa.npc_assembler.client.api.BlockPanel;
import net.to0pa.npc_assembler.impl.block.BlockKinds;
import net.to0pa.npc_assembler.impl.block.BlockValue;
import net.to0pa.npc_assembler.impl.block.ItemValue;
import net.to0pa.npc_assembler.impl.block.NumberValue;
import net.to0pa.npc_assembler.impl.block.BooleanValue;
import net.to0pa.npc_assembler.impl.block.TextValue;
import net.to0pa.npc_assembler.impl.block.TimeUnitValue;
import net.to0pa.npc_assembler.impl.block.Wait;
import net.to0pa.npc_assembler.impl.util.RichText;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

// Editors of the value blocks (the ones that go in the holes of external settings). A value block shows
// its summary as its text.
@ApiStatus.Internal
final class ValueEditors {
    private ValueEditors() {}

    // longest text shown on a Text value block (it grows with its text)
    private static final int TEXT_SHOWN = 18;

    static void register() {
        BlockEditors.register(BlockKinds.BLOCK_VALUE, new BlockEditor<BlockValue>() {
            @Override
            public String summary(BlockValue block, NpcProgram program) {
                return "";
            }

            @Override
            public void buildPanel(BlockPanel panel, BlockValue block) {
                // blocks only: the picker lists only blocks and other typed ids are refused
                ((Inspector) panel).blockField("npc_assembler.editor.value", block.item);
            }
        });
        BlockEditors.register(BlockKinds.ITEM_VALUE, new BlockEditor<ItemValue>() {
            @Override
            public String summary(ItemValue block, NpcProgram program) {
                return "";
            }

            @Override
            public void buildPanel(BlockPanel panel, ItemValue block) {
                ((Inspector) panel).itemOnlyField("npc_assembler.editor.value", block.item);
            }
        });
        BlockEditors.register(BlockKinds.TEXT_VALUE, new BlockEditor<TextValue>() {
            @Override
            public String summary(TextValue block, NpcProgram program) {
                String text = RichText.plain(block.text).replace('\n', ' ');
                return text.length() > TEXT_SHOWN ? text.substring(0, TEXT_SHOWN - 1) + "\u2026" : text;
            }

            @Override
            public void buildPanel(BlockPanel panel, TextValue block) {
                panel.displayTextField("npc_assembler.editor.value", block.text, TextValue.MAX_LENGTH, value -> block.text = value);
            }
        });
        BlockEditors.register(BlockKinds.NUMBER_VALUE, new BlockEditor<NumberValue>() {
            @Override
            public String summary(NumberValue block, NpcProgram program) {
                return Inspector.formatSpeed(block.number);
            }

            @Override
            public void buildPanel(BlockPanel panel, NumberValue block) {
                panel.numberField("npc_assembler.editor.value", block.number, value -> block.number = NumberValue.clamp(value));
            }
        });
        BlockEditors.register(BlockKinds.TIME_UNIT_VALUE, new BlockEditor<TimeUnitValue>() {
            @Override
            public String summary(TimeUnitValue block, NpcProgram program) {
                return Component.translatable(block.unit.translationKey()).getString();
            }

            @Override
            public void buildPanel(BlockPanel panel, TimeUnitValue block) {
                panel.choice("npc_assembler.editor.wait_unit", List.of(Wait.Unit.values()), block.unit,
                        value -> Component.translatable(value.translationKey()), value -> block.unit = value);
            }
        });
        BlockEditors.register(BlockKinds.BOOLEAN_VALUE, new BlockEditor<BooleanValue>() {
            @Override
            public String summary(BooleanValue block, NpcProgram program) {
                return Component.translatable(block.value ? "npc_assembler.editor.value_true" : "npc_assembler.editor.value_false").getString();
            }

            @Override
            public void buildPanel(BlockPanel panel, BooleanValue block) {
                panel.choice("npc_assembler.editor.value", List.of(true, false), block.value,
                        value -> Component.translatable(value ? "npc_assembler.editor.value_true" : "npc_assembler.editor.value_false"),
                        value -> block.value = value);
            }
        });
    }
}
