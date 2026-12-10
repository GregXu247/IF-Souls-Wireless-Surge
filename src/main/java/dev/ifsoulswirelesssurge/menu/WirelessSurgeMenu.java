package dev.ifsoulswirelesssurge.menu;

import dev.ifsoulswirelesssurge.registry.ModBlocks;
import dev.ifsoulswirelesssurge.registry.ModMenus;
import dev.ifsoulswirelesssurge.surge.WirelessSurgeBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Surge slot plus the player inventory. The binding list is read from the synced block entity. */
public class WirelessSurgeMenu extends AbstractContainerMenu {
    public static final int SURGE_SLOT_X = 8;
    public static final int SURGE_SLOT_Y = 20;
    public static final int INVENTORY_Y = 114;

    private final BlockPos pos;
    private final ContainerLevelAccess access;

    /** Client side, opened from the server's packet. */
    public WirelessSurgeMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos(), new WirelessSurgeBlockEntity.SurgeSlot());
    }

    /** Server side. */
    public WirelessSurgeMenu(int containerId, Inventory inventory, WirelessSurgeBlockEntity surge) {
        this(containerId, inventory, surge.getBlockPos(), surge.surges());
    }

    private WirelessSurgeMenu(int containerId, Inventory inventory, BlockPos pos, IItemHandler surges) {
        super(ModMenus.WIRELESS_SURGE.get(), containerId);
        this.pos = pos;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        addSlot(new SlotItemHandler(surges, 0, SURGE_SLOT_X, SURGE_SLOT_Y) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (getItemHandler() instanceof WirelessSurgeBlockEntity.SurgeSlot slot) {
                    slot.changedInPlace();
                }
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
    }

    public BlockPos pos() {
        return pos;
    }

    @Nullable
    public WirelessSurgeBlockEntity surge(Player player) {
        return player.level().getBlockEntity(pos) instanceof WirelessSurgeBlockEntity surge ? surge : null;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!WirelessSurgeBlockEntity.isSoulSurge(stack) || !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.WIRELESS_SURGE.get());
    }
}
