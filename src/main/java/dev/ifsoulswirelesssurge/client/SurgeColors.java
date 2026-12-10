package dev.ifsoulswirelesssurge.client;

import dev.ifsoulswirelesssurge.surge.BindingStatus;

/** Overlay / screen colours per binding status (RGB). */
public final class SurgeColors {
    /** Wireless surge theme: light purple. */
    public static final int ACTIVE = 0xB57BFF;
    /** Blocked by a physical Soul Surge on the same face. */
    public static final int BLOCKED = 0xFF3B3B;
    /** Paused for another reason (no souls, unloaded, out of range, nothing to accelerate). */
    public static final int IDLE = 0x9A9A9A;

    private SurgeColors() {
    }

    public static int of(BindingStatus status) {
        return switch (status) {
            case ACTIVE -> ACTIVE;
            case BLOCKED -> BLOCKED;
            case IDLE -> IDLE;
        };
    }
}
