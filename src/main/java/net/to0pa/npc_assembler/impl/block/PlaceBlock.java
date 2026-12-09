package net.to0pa.npc_assembler.impl.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.to0pa.npc_assembler.api.BlockContext;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import org.jetbrains.annotations.ApiStatus;

// The NPC places a block at the position, turned like a player standing where the NPC stands would place it.
// The block is the chosen item, or the item in the NPC's hand (not used up). An occupied spot is skipped
// unless #replace is on (air, water, grass and other replaceable blocks are always replaced).
@ApiStatus.Internal
public final class PlaceBlock extends WorldBlock {
    public final ItemSpec block;
    public boolean useHeldItem;
    public boolean replace;

    public PlaceBlock(String id, int x, int y, int z, ItemSpec block) {
        super(id, x, y, z);
        this.block = block;
    }

    public static PlaceBlock createDefault() {
        return new PlaceBlock(null, 0, 64, 0, new ItemSpec("minecraft:stone", 1, null));
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.PLACE_BLOCK;
    }

    @Override
    public BlockResult run(BlockContext context) {
        ServerLevel level = context.level();
        BlockPos pos = target(context);
        if (!level.isLoaded(pos)) {
            return BlockResult.next();
        }
        ItemStack stack = useHeldItem ? heldItem(context).copyWithCount(1) : block.stack(level.registryAccess()).copyWithCount(1);
        if (!(stack.getItem() instanceof BlockItem blockItem)) {
            return BlockResult.next();
        }
        boolean occupied = !level.getBlockState(pos).canBeReplaced();
        if (occupied && !replace) {
            return BlockResult.next();
        }
        boolean restoring = restores(context);
        if (restoring) {
            rememberBlock(context, pos);
        }
        lookAndSwing(context, pos, LOOK_TICKS);
        if (occupied) {
            if (restoring && level.getBlockEntity(pos) instanceof Clearable container) {
                container.clearContent(); // its items come back with it, so don't drop them too
            }
            level.removeBlock(pos, false);
        }
        ServerPlayer actor = actor(context, pos);
        actor.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Direction side = sideFacing(context, pos);
        blockItem.place(new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, stack, hitOn(pos, side)));
        actor.getInventory().clearContent();
        return BlockResult.next();
    }

    public boolean isValid() {
        return useHeldItem || Trade.item(block.id).map(item -> item instanceof BlockItem).orElse(false);
    }

    @Override
    protected void write(ValueOutput output) {
        writeCommon(output);
        if (useHeldItem) {
            output.putBoolean("use_held_item", true);
        } else {
            output.store("block", ItemSpec.CODEC, block);
        }
        if (replace) {
            output.putBoolean("replace", true);
        }
    }

    static PlaceBlock read(String id, ValueInput input) {
        PlaceBlock block = new PlaceBlock(id, 0, 0, 0,
                input.read("block", ItemSpec.CODEC).orElseGet(() -> new ItemSpec("minecraft:stone", 1, null)));
        block.readCommon(input);
        block.useHeldItem = input.getBooleanOr("use_held_item", false);
        block.replace = input.getBooleanOr("replace", false);
        return block;
    }

    @Override
    public PlaceBlock copy() {
        PlaceBlock copy = copyCommon(new PlaceBlock(id, x, y, z, block.copy()));
        copy.useHeldItem = useHeldItem;
        copy.replace = replace;
        return copy;
    }
}
