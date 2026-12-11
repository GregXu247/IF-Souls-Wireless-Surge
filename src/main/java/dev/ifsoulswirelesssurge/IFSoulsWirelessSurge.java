package dev.ifsoulswirelesssurge;

import com.mojang.logging.LogUtils;
import dev.ifsoulswirelesssurge.network.ModNetwork;
import dev.ifsoulswirelesssurge.registry.ModBlockEntities;
import dev.ifsoulswirelesssurge.registry.ModBlocks;
import dev.ifsoulswirelesssurge.registry.ModCreativeTabs;
import dev.ifsoulswirelesssurge.registry.ModItems;
import dev.ifsoulswirelesssurge.registry.ModMenus;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(IFSoulsWirelessSurge.MOD_ID)
public final class IFSoulsWirelessSurge {
    public static final String MOD_ID = "ifsouls_wireless_surge";
    public static final Logger LOGGER = LogUtils.getLogger();

    public IFSoulsWirelessSurge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        ModNetwork.register();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
