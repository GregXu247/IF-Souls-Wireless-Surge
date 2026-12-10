package dev.ifsoulswirelesssurge.linker;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.registry.ModDataComponents;
import dev.ifsoulswirelesssurge.surge.BoundFace;
import dev.ifsoulswirelesssurge.surge.WirelessSurgeBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Soul Linker. Sneak-right-click a wireless surge to select it; right-click any face of a block to
 * bind it to the selected surge, again to unbind. Runs in {@code onItemUseFirst} so a machine's own
 * GUI does not open instead.
 */
public class SoulLinkerItem extends Item {
    private static final String MSG = "message." + IFSoulsWirelessSurge.MOD_ID + ".";

    public SoulLinkerItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static GlobalPos selected(ItemStack stack) {
        return stack.get(ModDataComponents.SELECTED_SURGE.get());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return selected(stack) != null;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos clicked = context.getClickedPos();
        boolean onSurge = level.getBlockEntity(clicked) instanceof WirelessSurgeBlockEntity;
        if (onSurge && (player == null || !player.isSecondaryUseActive())) {
            return InteractionResult.PASS; // plain click on a wireless surge opens its screen
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (onSurge) {
            stack.set(ModDataComponents.SELECTED_SURGE.get(), GlobalPos.of(level.dimension(), clicked.immutable()));
            tell(player, Component.translatable(MSG + "selected", pos(clicked)));
            return InteractionResult.SUCCESS;
        }
        tell(player, toggle((ServerLevel) level, stack, new BoundFace(clicked, context.getClickedFace())));
        return InteractionResult.SUCCESS;
    }

    private static Component toggle(ServerLevel level, ItemStack stack, BoundFace face) {
        GlobalPos selected = selected(stack);
        if (selected == null) {
            return Component.translatable(MSG + "no_selection");
        }
        if (!selected.dimension().equals(level.dimension())) {
            return Component.translatable(MSG + "other_dimension");
        }
        BlockPos surgePos = selected.pos();
        if (!level.isLoaded(surgePos)) {
            return Component.translatable(MSG + "surge_unloaded", pos(surgePos));
        }
        if (!(level.getBlockEntity(surgePos) instanceof WirelessSurgeBlockEntity surge)) {
            stack.remove(ModDataComponents.SELECTED_SURGE.get());
            return Component.translatable(MSG + "surge_missing", pos(surgePos));
        }
        WirelessSurgeBlockEntity.ToggleOutcome outcome = surge.toggle(level, face);
        Component target = Component.translatable(MSG + "face",
                Component.translatable(MSG + "dir." + face.face().getSerializedName()),
                level.getBlockState(face.pos()).getBlock().getName());
        return switch (outcome.result()) {
            case BOUND -> Component.translatable(MSG + "bound", target, outcome.used(), outcome.capacity());
            case BOUND_BLOCKED -> Component.translatable(MSG + "bound_blocked", target, outcome.used(), outcome.capacity());
            case UNBOUND -> Component.translatable(MSG + "unbound", target, outcome.used(), outcome.capacity());
            case CANT_ACCELERATE -> Component.translatable(MSG + "cant_accelerate");
            case TOO_FAR -> Component.translatable(MSG + "too_far", outcome.distance(), outcome.range());
            case OCCUPIED -> Component.translatable(MSG + "occupied", pos(outcome.occupant()));
            case NO_CAPACITY -> Component.translatable(MSG + "no_capacity", outcome.capacity());
        };
    }

    private static void tell(@Nullable Player player, Component message) {
        if (player != null) {
            player.displayClientMessage(message, true);
        }
    }

    public static MutableComponent pos(BlockPos pos) {
        return Component.translatable(MSG + "pos", pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GlobalPos selected = selected(stack);
        if (selected == null) {
            tooltip.add(Component.translatable("tooltip." + IFSoulsWirelessSurge.MOD_ID + ".linker.none")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip." + IFSoulsWirelessSurge.MOD_ID + ".linker.selected",
                    pos(selected.pos()), selected.dimension().location().toString()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tooltip.add(Component.translatable("tooltip." + IFSoulsWirelessSurge.MOD_ID + ".linker.usage1")
                .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip." + IFSoulsWirelessSurge.MOD_ID + ".linker.usage2")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
