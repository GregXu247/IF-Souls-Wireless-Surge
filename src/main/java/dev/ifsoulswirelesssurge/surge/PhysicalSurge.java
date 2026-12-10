package dev.ifsoulswirelesssurge.surge;

import com.buuz135.industrialforegoingsouls.block.SoulSurgeBlock;
import com.hrznstudio.titanium.block.RotatableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Where IF Souls' own Soul Surges sit. */
public final class PhysicalSurge {
    private PhysicalSurge() {
    }

    /**
     * Whether a physical Soul Surge is attached to {@code face} of the block at {@code target}, i.e. it
     * sits in the neighbouring cell on that side and points into the target (a surge placed on face F
     * of a block has FACING = F and accelerates {@code surgePos.relative(F.getOpposite())}). Never loads
     * chunks: a surge in an unloaded chunk does not run, so it does not count.
     */
    public static boolean coversFace(Level level, BlockPos target, Direction face) {
        BlockPos surgePos = target.relative(face);
        if (!level.isLoaded(surgePos)) {
            return false;
        }
        BlockState state = level.getBlockState(surgePos);
        return state.getBlock() instanceof SoulSurgeBlock && state.getValue(RotatableBlock.FACING_ALL) == face;
    }
}
