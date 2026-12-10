package dev.ifsoulswirelesssurge.registry;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.linker.SoulLinkerItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(IFSoulsWirelessSurge.MOD_ID);

    public static final DeferredItem<BlockItem> WIRELESS_SURGE = ITEMS.registerSimpleBlockItem(
            ModBlocks.WIRELESS_SURGE, new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<SoulLinkerItem> SOUL_LINKER = ITEMS.registerItem(
            "soul_linker", SoulLinkerItem::new, new Item.Properties().stacksTo(1));

    private ModItems() {
    }
}
