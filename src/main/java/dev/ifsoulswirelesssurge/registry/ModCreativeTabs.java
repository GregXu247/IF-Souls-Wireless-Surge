package dev.ifsoulswirelesssurge.registry;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, IFSoulsWirelessSurge.MOD_ID);

    public static final Supplier<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + IFSoulsWirelessSurge.MOD_ID))
            .icon(() -> ModItems.WIRELESS_SURGE.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(ModItems.WIRELESS_SURGE.get());
                output.accept(ModItems.SOUL_LINKER.get());
            })
            .build());

    private ModCreativeTabs() {
    }
}
