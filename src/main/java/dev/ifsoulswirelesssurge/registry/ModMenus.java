package dev.ifsoulswirelesssurge.registry;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.menu.WirelessSurgeMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, IFSoulsWirelessSurge.MOD_ID);

    public static final RegistryObject<MenuType<WirelessSurgeMenu>> WIRELESS_SURGE =
            MENUS.register("wireless_soul_surge", () -> IForgeMenuType.create(WirelessSurgeMenu::new));

    private ModMenus() {
    }
}
