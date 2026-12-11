package dev.ifsoulswirelesssurge.registry;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.surge.WirelessSurgeBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, IFSoulsWirelessSurge.MOD_ID);

    @SuppressWarnings("DataFlowIssue") // vanilla passes null for the datafixer type
    public static final RegistryObject<BlockEntityType<WirelessSurgeBlockEntity>> WIRELESS_SURGE =
            BLOCK_ENTITIES.register("wireless_soul_surge", () -> BlockEntityType.Builder
                    .of(WirelessSurgeBlockEntity::new, ModBlocks.WIRELESS_SURGE.get())
                    .build(null));

    private ModBlockEntities() {
    }
}
