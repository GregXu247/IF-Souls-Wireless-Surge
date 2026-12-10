package dev.ifsoulswirelesssurge.surge;

/** What a binding did on the last server tick; synced to clients for the overlay and particles. */
public enum BindingStatus {
    /** Accelerating the face (a soul is burning for it). */
    ACTIVE,
    /** A physical Soul Surge sits on the same face: it takes priority, the binding pauses. */
    BLOCKED,
    /** Paused for any other reason: no souls, not on a soul network, target unloaded or out of range, nothing to accelerate. */
    IDLE;

    private static final BindingStatus[] VALUES = values();

    public static BindingStatus byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : IDLE;
    }
}
