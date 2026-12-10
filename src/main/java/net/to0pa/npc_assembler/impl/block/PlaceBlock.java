package net.to0pa.npc_assembler.impl.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.to0pa.npc_assembler.api.BlockContext;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.List;

// The NPC places a block at the position, with the same block context as a player would have.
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
        ServerPlayer actor = actor(context, pos);
        actor.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPlaceContext placing = new BlockPlaceContext(actor, InteractionHand.MAIN_HAND, stack,
                hitOn(pos, sideFacing(context, pos)));
        if (occupied) {
            replaceWith(level, pos, stack, placing, restoring);
        } else {
            stack.useOn(placing); // through the stack, so the loader's block place event fires
        }

        actor.getInventory().clearContent();
        return BlockResult.next();
    }

    // Takes the old block out without updating its neighbors, and puts it back if the new one can't be placed.
    private static void replaceWith(ServerLevel level, BlockPos pos, ItemStack stack, BlockPlaceContext placing,
                                    boolean restoring) {
        BlockState oldState = level.getBlockState(pos);
        CompoundTag oldData = blockEntityData(level, pos);
        List<ItemStack> contents = new ArrayList<>();
        if (level.getBlockEntity(pos) instanceof Container container) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                contents.add(container.getItem(slot).copy());
            }

            container.clearContent(); // or removing the block spills them before we know it can be replaced
        }

        int quietly = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        level.setBlock(pos, level.getFluidState(pos).createLegacyBlock(), quietly);
        // a new context: what can be replaced is decided when it is made
        InteractionResult result = stack.useOn(new BlockPlaceContext(placing.getPlayer(), placing.getHand(), stack,
                new BlockHitResult(placing.getClickLocation(), placing.getClickedFace(), pos, false)));
        if (!result.consumesAction()) {
            level.setBlock(pos, oldState, quietly);
            loadBlockEntityData(level, pos, oldData);
        } else if (!restoring) { // when restoring, the items come back with the block, so don't drop them too
            for (ItemStack item : contents) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), item);
            }
        }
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
