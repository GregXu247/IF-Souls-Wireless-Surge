package dev.ifsoulswirelesssurge.network;

import dev.ifsoulswirelesssurge.linker.SoulLinkerItem;
import dev.ifsoulswirelesssurge.registry.ModItems;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

/**
 * Ctrl-right-click with a soul linker: bind every face of the clicked block. The client cancels the
 * normal use and sends this instead (ctrl is only known client-side).
 */
public record BindAllPacket(BlockPos pos, Direction face, boolean mainHand) {
    public static void encode(BindAllPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.pos);
        buf.writeEnum(packet.face);
        buf.writeBoolean(packet.mainHand);
    }

    public static BindAllPacket decode(FriendlyByteBuf buf) {
        return new BindAllPacket(buf.readBlockPos(), buf.readEnum(Direction.class), buf.readBoolean());
    }

    /** Same checks as a normal block use: linker in hand, block loaded and in reach. */
    public static void handle(BindAllPacket packet, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null || player.isSpectator()) {
                return;
            }
            ItemStack stack = player.getItemInHand(packet.mainHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
            if (!stack.is(ModItems.SOUL_LINKER.get())
                    || !player.serverLevel().isLoaded(packet.pos)
                    || !player.canReach(packet.pos, 1.0)) {
                return;
            }
            SoulLinkerItem.bindAll(player, stack, packet.pos, packet.face);
        });
        context.get().setPacketHandled(true);
    }
}
