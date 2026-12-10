package dev.ifsoulswirelesssurge.network;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.linker.SoulLinkerItem;
import dev.ifsoulswirelesssurge.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Ctrl-right-click with a soul linker: bind every face of the clicked block. The client cancels the
 * normal use and sends this instead (ctrl is only known client-side).
 */
public record BindAllPayload(BlockPos pos, Direction face, boolean mainHand) implements CustomPacketPayload {
    public static final Type<BindAllPayload> TYPE = new Type<>(IFSoulsWirelessSurge.id("bind_all"));
    public static final StreamCodec<FriendlyByteBuf, BindAllPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, BindAllPayload::pos,
            Direction.STREAM_CODEC, BindAllPayload::face,
            ByteBufCodecs.BOOL, BindAllPayload::mainHand,
            BindAllPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Runs on the server thread. Same checks as a normal block use: linker in hand, block in reach. */
    public static void handle(BindAllPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || player.isSpectator()) {
            return;
        }
        ItemStack stack = player.getItemInHand(payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        if (!stack.is(ModItems.SOUL_LINKER.get())
                || !player.serverLevel().isLoaded(payload.pos())
                || !player.canInteractWithBlock(payload.pos(), 1.0)) {
            return;
        }
        SoulLinkerItem.bindAll(player, stack, payload.pos(), payload.face());
    }
}
