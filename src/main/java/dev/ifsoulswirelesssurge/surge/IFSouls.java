package dev.ifsoulswirelesssurge.surge;

import com.buuz135.industrialforegoingsouls.IndustrialForegoingSouls;
import com.buuz135.industrialforegoingsouls.block.tile.SoulLaserBaseBlockEntity;
import com.buuz135.industrialforegoingsouls.block_network.SoulNetwork;
import com.hrznstudio.titanium.block_network.element.NetworkElement;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * IF Souls 1.20.1 access in one place. Its blocks are {@code Pair<RegistryObject<Block>, ...>}, and its
 * soul network holds no souls: they sit in the Soul Laser Bases on the network, and a Soul Surge burns
 * one from the first base that has any (same as {@code SoulSurgeBlockEntity.serverTick}).
 */
public final class IFSouls {
    private IFSouls() {
    }

    public static Block surgeBlock() {
        return IndustrialForegoingSouls.SOUL_SURGE_BLOCK.getKey().get();
    }

    public static Item surgeItem() {
        return surgeBlock().asItem();
    }

    public static Block pipeBlock() {
        return IndustrialForegoingSouls.SOUL_PIPE_BLOCK.getKey().get();
    }

    public static Block laserBaseBlock() {
        return IndustrialForegoingSouls.SOUL_LASER_BLOCK.getKey().get();
    }

    /** Burns one soul from the first Soul Laser Base on the network that has one. */
    public static boolean useSoul(SoulNetwork network) {
        for (NetworkElement drill : network.getSoulLaserDrills().toArray(NetworkElement[]::new)) {
            if (drill.getLevel().isLoaded(drill.getPos())
                    && drill.getLevel().getBlockEntity(drill.getPos()) instanceof SoulLaserBaseBlockEntity base
                    && base.getSoulAmount() > 0) {
                base.useSoul();
                return true;
            }
        }
        return false;
    }
}
