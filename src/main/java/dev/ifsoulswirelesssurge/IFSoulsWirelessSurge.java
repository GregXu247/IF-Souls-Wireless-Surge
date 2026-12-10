package dev.ifsoulswirelesssurge;

import com.mojang.logging.LogUtils;
import dev.ifsoulswirelesssurge.network.BindAllPayload;
import dev.ifsoulswirelesssurge.registry.ModBlockEntities;
import dev.ifsoulswirelesssurge.registry.ModBlocks;
import dev.ifsoulswirelesssurge.registry.ModCreativeTabs;
import dev.ifsoulswirelesssurge.registry.ModDataComponents;
import dev.ifsoulswirelesssurge.registry.ModItems;
import dev.ifsoulswirelesssurge.registry.ModMenus;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;

@Mod(IFSoulsWirelessSurge.MOD_ID)
public final class IFSoulsWirelessSurge {
    public static final String MOD_ID = "ifsouls_wireless_surge";
    public static final Logger LOGGER = LogUtils.getLogger();

    public IFSoulsWirelessSurge(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModDataComponents.COMPONENTS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        modBus.addListener(IFSoulsWirelessSurge::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(BindAllPayload.TYPE, BindAllPayload.STREAM_CODEC, BindAllPayload::handle);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
