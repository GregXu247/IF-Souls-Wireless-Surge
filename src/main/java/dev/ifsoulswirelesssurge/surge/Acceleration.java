package dev.ifsoulswirelesssurge.surge;

import com.buuz135.industrialforegoingsouls.config.ConfigSoulSurge;
import com.buuz135.industrialforegoingsouls.tag.SoulTags;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The acceleration of IF Souls' {@code SoulSurgeBlockEntity.serverTick} for one target cell, with the
 * same config values and tags. Split into {@link #plan} and {@link Plan#run} so the caller only burns a
 * soul when something will actually be accelerated (the original burns one even for a target it
 * cannot accelerate).
 *
 * <ul>
 *   <li>block entity with a ticker: {@code ACCELERATION_TICK} extra ticker calls per tick;</li>
 *   <li>block without a block entity: with chance {@code RANDOM_TICK_ACCELERATION_CHANCE},
 *       {@code BLOCK_ACCELERATION_TICK} extra random ticks (only for randomly ticking blocks here; the
 *       original also spends soul time on blocks such as stone where a random tick does nothing);</li>
 *   <li>air: {@code ENTITIES_ACCELERATION_TICK} extra ticks for each living entity in the cell.</li>
 * </ul>
 * Soul time spent per tick matches the original: 1 for a block, 1 per entity.
 */
public final class Acceleration {
    private Acceleration() {
    }

    /** What will be accelerated at {@code target} this tick, or null for nothing. Target must be loaded. */
    @Nullable
    public static Plan plan(ServerLevel level, BlockPos target) {
        BlockState state = level.getBlockState(target);
        if (state.isAir()) {
            List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, new AABB(target),
                    entity -> !entity.getType().is(SoulTags.Entities.CANT_ACCELERATE));
            return entities.isEmpty() ? null : new EntitiesPlan(entities);
        }
        if (cannotAccelerate(state)) {
            return null;
        }
        BlockEntity blockEntity = level.getBlockEntity(target);
        if (blockEntity != null) {
            BlockEntityTicker<BlockEntity> ticker = ticker(level, state, blockEntity);
            return ticker == null ? null : new TickerPlan(target, state, blockEntity, ticker);
        }
        return state.isRandomlyTicking() ? new RandomTickPlan(target, state) : null;
    }

    /** IF Souls' block tags that exclude a block from acceleration (its own and the common one). */
    public static boolean cannotAccelerate(BlockState state) {
        return state.is(SoulTags.Blocks.CANT_ACCELERATE) || state.is(SoulTags.Blocks.FORGE_CANT_ACCELERATE);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private static BlockEntityTicker<BlockEntity> ticker(ServerLevel level, BlockState state, BlockEntity blockEntity) {
        return state.getTicker(level, (BlockEntityType<BlockEntity>) blockEntity.getType());
    }

    /** One tick worth of acceleration. */
    public interface Plan {
        /** Accelerates and returns the soul time spent (ticks). */
        int run(ServerLevel level);
    }

    private record TickerPlan(BlockPos pos, BlockState state, BlockEntity blockEntity,
                              BlockEntityTicker<BlockEntity> ticker) implements Plan {
        @Override
        public int run(ServerLevel level) {
            for (int i = 0; i < ConfigSoulSurge.ACCELERATION_TICK; i++) {
                ticker.tick(level, pos, state, blockEntity);
            }
            return 1;
        }
    }

    private record RandomTickPlan(BlockPos pos, BlockState state) implements Plan {
        @Override
        public int run(ServerLevel level) {
            if (level.random.nextDouble() < ConfigSoulSurge.RANDOM_TICK_ACCELERATION_CHANCE) {
                for (int i = 0; i < ConfigSoulSurge.BLOCK_ACCELERATION_TICK; i++) {
                    state.randomTick(level, pos, level.random);
                }
            }
            return 1;
        }
    }

    private record EntitiesPlan(List<LivingEntity> entities) implements Plan {
        @Override
        public int run(ServerLevel level) {
            for (LivingEntity entity : entities) {
                for (int i = 0; i < ConfigSoulSurge.ENTITIES_ACCELERATION_TICK; i++) {
                    entity.tick();
                }
            }
            return entities.size();
        }
    }
}
