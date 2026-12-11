package net.to0pa.npc_assembler.impl.block;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.to0pa.npc_assembler.api.BlockContext;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.api.ExternalSetting;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Locale;

// The NPC right or left clicks a block with the item in its hand.
// A left click hits the block without breaking it (Destroy block does that).
@ApiStatus.Internal
public final class WorldInteraction extends WorldBlock {
    public enum Click implements StringRepresentable {
        RIGHT, LEFT;

        public static final Codec<Click> CODEC = StringRepresentable.fromEnum(Click::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public String translationKey() {
            return "npc_assembler.editor.world_click." + getSerializedName();
        }
    }

    // the click is a choice no value block gives: only the shared settings can be external
    private static final List<ExternalSetting<?>> EXTERNAL_SETTINGS = worldSettings();

    public Click click;

    public WorldInteraction(String id, int x, int y, int z, Click click) {
        super(id, x, y, z);
        this.click = click;
    }

    public static WorldInteraction createDefault() {
        return new WorldInteraction(null, 0, 64, 0, Click.RIGHT);
    }

    @Override
    public List<ExternalSetting<?>> externalSettings() {
        return EXTERNAL_SETTINGS;
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.WORLD_INTERACTION;
    }

    @Override
    public BlockResult run(BlockContext context) {
        ServerLevel level = context.level();
        BlockPos pos = target(context);
        if (!level.isLoaded(pos)) {
            return BlockResult.next();
        }

        Direction side = sideFacing(context, pos);
        if (restores(context)) {
            rememberBlock(context, pos);
            if (click == Click.RIGHT) {
                rememberBlock(context, pos.relative(side)); // where a held block would be placed
            }

            rememberHeldItem(context);
        }

        lookAndSwing(context, pos, LOOK_TICKS);
        ServerPlayer actor = actor(context, pos);
        if (click == Click.RIGHT) {
            actor.gameMode.useItemOn(actor, level, actor.getMainHandItem(), InteractionHand.MAIN_HAND, hitOn(pos, side));
        } else {
            level.getBlockState(pos).attack(level, pos, actor);
        }

        giveBack(context, actor);
        return BlockResult.next();
    }

    @Override
    protected void write(ValueOutput output) {
        writeCommon(output);
        if (click != Click.RIGHT) {
            output.store("click", Click.CODEC, click);
        }
    }

    static WorldInteraction read(String id, ValueInput input) {
        WorldInteraction block = new WorldInteraction(id, 0, 0, 0, input.read("click", Click.CODEC).orElse(Click.RIGHT));
        block.readCommon(input);
        return block;
    }

    @Override
    public WorldInteraction copy() {
        return copyCommon(new WorldInteraction(id, x, y, z, click));
    }
}
