package dev.ifsoulswirelesssurge;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Server-side balance values. Acceleration strength and soul cost are not here: they follow
 * IF Souls' own Soul Surge config, so a wireless binding always equals a physical surge.
 */
public final class ServerConfig {
    public static final ForgeConfigSpec SPEC;

    /** Largest distance between a wireless surge and a bound block, in blocks (same dimension only). */
    public static final ForgeConfigSpec.IntValue RANGE;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("wirelessSurge");
        RANGE = builder
                .comment("Largest distance (in blocks, measured between block centres) between a wireless soul",
                        "surge and a block face it is bound to. Same dimension only. Bindings that end up",
                        "farther away after lowering this value pause until it is raised again.")
                .defineInRange("range", 32, 1, 256);
        builder.pop();
        SPEC = builder.build();
    }

    private ServerConfig() {
    }

    /** Current range, or the default before the server config has loaded (e.g. on a client). */
    public static int range() {
        return SPEC.isLoaded() ? RANGE.get() : RANGE.getDefault();
    }
}
