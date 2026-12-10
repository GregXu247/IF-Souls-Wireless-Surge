package dev.ifsoulswirelesssurge.client;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = IFSoulsWirelessSurge.MOD_ID, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.WIRELESS_SURGE.get(), WirelessSurgeScreen::new);
    }
}
