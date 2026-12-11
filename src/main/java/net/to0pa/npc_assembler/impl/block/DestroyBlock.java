package net.to0pa.npc_assembler.impl.block;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.to0pa.npc_assembler.api.BlockContext;
import net.to0pa.npc_assembler.api.BlockKind;
import net.to0pa.npc_assembler.api.BlockResult;
import net.to0pa.npc_assembler.api.ExternalSetting;
import net.to0pa.npc_assembler.api.ValueType;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueInput;
import net.to0pa.npc_assembler.impl.backport.valueio.ValueOutput;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Locale;

// The NPC breaks a block, at once or in the time a survival player holding the NPC's item would take.
// Unbreakable blocks are skipped. Drops follow the held tool like in survival.
// Nothing drops when the block is restored afterwards.
@ApiStatus.Internal
public final class DestroyBlock extends WorldBlock {
    private static final int SWING_INTERVAL = 5;

    public enum Speed implements StringRepresentable {
        SURVIVAL, INSTANT;

        public static final Codec<Speed> CODEC = StringRepresentable.fromEnum(Speed::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public String translationKey() {
            return "npc_assembler.editor.destroy_speed." + getSerializedName();
        }
    }

    // the speed is a choice no value block gives
    public static final ExternalSetting<Boolean> DROPS_SETTING =
            new ExternalSetting<>("drops", "npc_assembler.editor.line.destroy_drops", ValueType.BOOLEAN);
    private static final List<ExternalSetting<?>> EXTERNAL_SETTINGS = worldSettings(DROPS_SETTING);

    public Speed speed;
    public boolean drops = true;

    public DestroyBlock(String id, int x, int y, int z, Speed speed) {
        super(id, x, y, z);
        this.speed = speed;
    }

    public static DestroyBlock createDefault() {
        return new DestroyBlock(null, 0, 64, 0, Speed.SURVIVAL);
    }

    @Override
    public List<ExternalSetting<?>> externalSettings() {
        return EXTERNAL_SETTINGS;
    }

    @Override
    public Object ownValue(ExternalSetting<?> setting) {
        return setting == DROPS_SETTING ? drops : super.ownValue(setting);
    }

    @Override
    public void setOwnValue(ExternalSetting<?> setting, Object value) {
        if (setting == DROPS_SETTING && value instanceof Boolean on) {
            drops = on;
        } else {
            super.setOwnValue(setting, value);
        }
    }

    @Override
    public BlockKind kind() {
        return BlockKinds.DESTROY_BLOCK;
    }

    @Override
    public BlockResult run(BlockContext context) {
        ServerLevel level = context.level();
        BlockPos pos = target(context);
        if (!level.isLoaded(pos)) {
            return BlockResult.next();
        }

        BlockState state = level.getBlockState(pos);
        ServerPlayer actor = actor(context, pos);
        float progressPerTick = state.isAir() ? 0 : state.getDestroyProgress(actor, level, pos);
        actor.getInventory().clearContent(); // only needed for the speed, and it is shared
        if (progressPerTick <= 0) {
            return BlockResult.next(); // air, bedrock, ...
        }

        int ticks = speed == Speed.INSTANT || progressPerTick >= 1 ? 0 : Mth.ceil(1 / progressPerTick);
        lookAndSwing(context, pos, LOOK_TICKS + ticks);
        if (ticks == 0) {
            destroy(context, level, pos);
            return BlockResult.next();
        }

        Entity breaker = context.source();
        // the cracks are keyed on the breaker's id, and vanilla doesn't send them to the player with that id
        int breakerId = context.npc() != null ? breaker.getId() : actor.getId();
        context.onEnd(() -> level.destroyBlockProgress(breakerId, pos, -1)); // the chat ended before the block broke
        int[] elapsed = {0};
        return BlockResult.waitUntil(() -> {
            elapsed[0]++;
            if (level.getBlockState(pos) != state) {
                level.destroyBlockProgress(breakerId, pos, -1); // changed meanwhile: give up
                return true;
            }

            if (elapsed[0] >= ticks) {
                level.destroyBlockProgress(breakerId, pos, -1);
                destroy(context, level, pos);
                return true;
            }

            level.destroyBlockProgress(breakerId, pos, elapsed[0] * 10 / ticks);
            if (looksAndSwings(context) && elapsed[0] % SWING_INTERVAL == 0) {
                swing(context.npc());
            }

            return false;
        }, true);
    }

    // Breaks through the fake player's game mode, so protection mods get their say.
    private void destroy(BlockContext context, ServerLevel level, BlockPos pos) {
        if (restores(context)) {
            rememberBlock(context, pos); // only now: a block that never broke must not be "restored" later
        }

        ServerPlayer actor = actor(context, pos);
        boolean dropping = valueOf(DROPS_SETTING, drops, context) && !restores(context);
        CompoundTag keptData = null;
        if (!dropping) {
            // creative drops nothing; the empty hand because swords can't break blocks in creative
            actor.getInventory().clearContent();
            actor.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
            if (level.getBlockEntity(pos) instanceof Clearable container) {
                keptData = blockEntityData(level, pos);
                container.clearContent(); // a chest's items shouldn't spill either
            }
        }

        if (!actor.gameMode.destroyBlock(pos)) {
            loadBlockEntityData(level, pos, keptData); // not allowed: give the container its items back
        }

        actor.getInventory().clearContent();
    }

    @Override
    protected void write(ValueOutput output) {
        writeCommon(output);
        if (speed != Speed.SURVIVAL) {
            output.store("speed", Speed.CODEC, speed);
        }

        if (!drops) {
            output.putBoolean("drops", false);
        }
    }

    static DestroyBlock read(String id, ValueInput input) {
        DestroyBlock block = new DestroyBlock(id, 0, 0, 0, input.read("speed", Speed.CODEC).orElse(Speed.SURVIVAL));
        block.readCommon(input);
        block.drops = input.getBooleanOr("drops", true);
        return block;
    }

    @Override
    public DestroyBlock copy() {
        DestroyBlock copy = copyCommon(new DestroyBlock(id, x, y, z, speed));
        copy.drops = drops;
        return copy;
    }
}
