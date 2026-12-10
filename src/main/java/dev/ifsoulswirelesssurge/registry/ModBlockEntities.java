package dev.ifsoulswirelesssurge.registry;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.surge.WirelessSurgeBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, IFSoulsWirelessSurge.MOD_ID);

    @SuppressWarnings("DataFlowIssue") // vanilla passes null for the datafixer type
    public static final Supplier<BlockEntityType<WirelessSurgeBlockEntity>> WIRELESS_SURGE =
            BLOCK_ENTITIES.register("wireless_soul_surge", () -> BlockEntityType.Builder
                    .of(WirelessSurgeBlockEntity::new, ModBlocks.WIRELESS_SURGE.get())
                    .build(null));

    private ModBlockEntities() {
    }
}
