package dev.ifsoulswirelesssurge.registry;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.menu.WirelessSurgeMenu;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, IFSoulsWirelessSurge.MOD_ID);

    public static final Supplier<MenuType<WirelessSurgeMenu>> WIRELESS_SURGE =
            MENUS.register("wireless_soul_surge", () -> IMenuTypeExtension.create(WirelessSurgeMenu::new));

    private ModMenus() {
    }
}
