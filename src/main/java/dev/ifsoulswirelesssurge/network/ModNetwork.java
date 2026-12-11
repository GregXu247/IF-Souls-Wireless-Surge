package dev.ifsoulswirelesssurge.network;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import java.util.Optional;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** The mod's single packet channel (Forge SimpleChannel). */
public final class ModNetwork {
    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            IFSoulsWirelessSurge.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, BindAllPacket.class, BindAllPacket::encode, BindAllPacket::decode,
                BindAllPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}
