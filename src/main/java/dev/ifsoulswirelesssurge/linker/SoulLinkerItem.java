package dev.ifsoulswirelesssurge.linker;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.surge.BindRules;
import dev.ifsoulswirelesssurge.surge.BoundFace;
import dev.ifsoulswirelesssurge.surge.WirelessSurgeBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

    private static final String SELECTED_TAG = "SelectedSurge";

    /** The wireless surge this linker has selected (stored in the stack's NBT). */
    @Nullable
    public static GlobalPos selected(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(SELECTED_TAG)) {
            return null;
        }
        return GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(SELECTED_TAG)).result().orElse(null);
    }

    private static void select(ItemStack stack, GlobalPos pos) {
        GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, pos).result()
                .ifPresent(nbt -> stack.getOrCreateTag().put(SELECTED_TAG, nbt));
    }

    private static void clearSelection(ItemStack stack) {
        stack.removeTagKey(SELECTED_TAG);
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
            select(stack, GlobalPos.of(level.dimension(), clicked.immutable()));
            tell(player, Component.translatable(MSG + "selected", pos(clicked)));
            return InteractionResult.SUCCESS;
        }
        tell(player, toggle((ServerLevel) level, stack, new BoundFace(clicked, context.getClickedFace())));
        return InteractionResult.SUCCESS;
    }

    /** The selected surge, or the message explaining why there is none usable. */
    private record Selection(@Nullable WirelessSurgeBlockEntity surge, @Nullable Component problem) {
    }

    private static Selection resolve(ServerLevel level, ItemStack stack) {
        GlobalPos selected = selected(stack);
        if (selected == null) {
            return new Selection(null, Component.translatable(MSG + "no_selection"));
        }
        if (!selected.dimension().equals(level.dimension())) {
            return new Selection(null, Component.translatable(MSG + "other_dimension"));
        }
        BlockPos surgePos = selected.pos();
        if (!level.isLoaded(surgePos)) {
            return new Selection(null, Component.translatable(MSG + "surge_unloaded", pos(surgePos)));
        }
        if (!(level.getBlockEntity(surgePos) instanceof WirelessSurgeBlockEntity surge)) {
            clearSelection(stack);
            return new Selection(null, Component.translatable(MSG + "surge_missing", pos(surgePos)));
        }
        return new Selection(surge, null);
    }

    private static Component toggle(ServerLevel level, ItemStack stack, BoundFace face) {
        Selection selection = resolve(level, stack);
        if (selection.surge() == null) {
            return selection.problem();
        }
        WirelessSurgeBlockEntity.ToggleOutcome outcome = selection.surge().toggle(level, face);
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

    /** Ctrl-right-click: bind every free face of the block, or unbind them all if none is left to bind. */
    public static void bindAll(ServerPlayer player, ItemStack stack, BlockPos target, Direction clickedFace) {
        ServerLevel level = player.serverLevel();
        if (level.getBlockEntity(target) instanceof WirelessSurgeBlockEntity) {
            return; // ctrl-click on a surge does nothing special
        }
        Selection selection = resolve(level, stack);
        if (selection.surge() == null) {
            tell(player, selection.problem());
            return;
        }
        WirelessSurgeBlockEntity.BulkOutcome outcome = selection.surge().bindAll(level, target, clickedFace);
        Component block = level.getBlockState(target).getBlock().getName();
        if (outcome.refused() == BindRules.Result.CANT_ACCELERATE) {
            tell(player, Component.translatable(MSG + "cant_accelerate"));
            return;
        }
        if (outcome.refused() == BindRules.Result.TOO_FAR) {
            tell(player, Component.translatable(MSG + "too_far", outcome.distance(), outcome.range()));
            return;
        }
        MutableComponent message;
        if (outcome.unbound() > 0) {
            message = Component.translatable(MSG + "all_unbound", outcome.unbound(), block, outcome.used(), outcome.capacity());
        } else if (outcome.bound() > 0) {
            message = Component.translatable(MSG + "all_bound", outcome.bound(), block, outcome.used(), outcome.capacity());
        } else {
            message = Component.translatable(MSG + "all_none", block);
        }
        if (outcome.occupied() > 0) {
            message.append(Component.translatable(MSG + "skip_occupied", outcome.occupied()));
        }
        if (outcome.physicalSurge() > 0) {
            message.append(Component.translatable(MSG + "skip_physical", outcome.physicalSurge()));
        }
        if (outcome.noCapacity() > 0) {
            message.append(Component.translatable(MSG + "skip_capacity", outcome.noCapacity()));
        }
        tell(player, message);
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
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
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
        tooltip.add(Component.translatable("tooltip." + IFSoulsWirelessSurge.MOD_ID + ".linker.usage3")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
