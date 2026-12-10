package dev.ifsoulswirelesssurge.surge;

import com.hrznstudio.titanium.block_network.INetworkDirectionalConnection;
import com.mojang.serialization.MapCodec;
import dev.ifsoulswirelesssurge.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Wireless Soul Surge block. Connects to soul pipes on every side (Titanium's
 * {@link INetworkDirectionalConnection}, which IF Souls' pipes and network elements check).
 */
public class WirelessSurgeBlock extends BaseEntityBlock implements INetworkDirectionalConnection {
    public static final MapCodec<WirelessSurgeBlock> CODEC = simpleCodec(WirelessSurgeBlock::new);
    /** Casing, emitter plate + crystal, and the four corner prongs (matches the block model). */
    private static final VoxelShape SHAPE = Shapes.or(
            box(0, 0, 0, 16, 12, 16),
            box(4, 12, 4, 12, 16, 12),
            box(1, 12, 1, 3, 16, 3), box(13, 12, 1, 15, 16, 3),
            box(1, 12, 13, 3, 16, 15), box(13, 12, 13, 15, 16, 15));

    public WirelessSurgeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WirelessSurgeBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModBlockEntities.WIRELESS_SURGE.get(), WirelessSurgeBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof WirelessSurgeBlockEntity surge) {
            serverPlayer.openMenu(surge, buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WirelessSurgeBlockEntity surge) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), surge.surges().getStackInSlot(0).copy());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public boolean canConnect(Level level, BlockPos pos, BlockState state, Direction direction) {
        return true;
    }
}
