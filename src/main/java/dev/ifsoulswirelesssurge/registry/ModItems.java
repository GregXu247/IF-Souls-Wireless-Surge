package dev.ifsoulswirelesssurge.registry;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.linker.SoulLinkerItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, IFSoulsWirelessSurge.MOD_ID);

    public static final RegistryObject<BlockItem> WIRELESS_SURGE = ITEMS.register("wireless_soul_surge",
            () -> new BlockItem(ModBlocks.WIRELESS_SURGE.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<SoulLinkerItem> SOUL_LINKER = ITEMS.register("soul_linker",
            () -> new SoulLinkerItem(new Item.Properties().stacksTo(1)));

    private ModItems() {
    }
}
