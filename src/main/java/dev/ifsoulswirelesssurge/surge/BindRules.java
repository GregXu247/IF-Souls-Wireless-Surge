package dev.ifsoulswirelesssurge.surge;

/** The order in which a bind/unbind click is decided. Pure, so it is unit-tested on its own. */
public final class BindRules {
    private BindRules() {
    }

    public enum Result {
        /** Bound and running (or waiting for souls). */
        BOUND,
        /** Bound, but a physical Soul Surge on the same face takes priority for now. */
        BOUND_BLOCKED,
        /** The face was bound to this surge; clicking it again unbinds it. */
        UNBOUND,
        /** The block is tagged as not accelerable (a Soul Surge, a wireless surge, ...). */
        CANT_ACCELERATE,
        /** Farther than the configured range. */
        TOO_FAR,
        /** Another wireless surge already binds this face. */
        OCCUPIED,
        /** Every installed Soul Surge is already used by a binding. */
        NO_CAPACITY;

        public boolean bound() {
            return this == BOUND || this == BOUND_BLOCKED;
        }
    }

    /**
     * @param boundHere     the face is already bound to this surge
     * @param cantAccelerate the target block carries a cant-accelerate tag
     * @param distanceSq    squared distance between the surge and the target (block centres)
     * @param range         configured range in blocks
     * @param occupied      another wireless surge holds this face
     * @param used          bindings this surge already has
     * @param capacity      Soul Surges installed in this surge
     * @param physicalSurge a physical Soul Surge is on this face right now
     */
    public static Result decide(boolean boundHere, boolean cantAccelerate, double distanceSq, int range,
                                boolean occupied, int used, int capacity, boolean physicalSurge) {
        if (boundHere) {
            return Result.UNBOUND;
        }
        if (cantAccelerate) {
            return Result.CANT_ACCELERATE;
        }
        if (distanceSq > (double) range * range) {
            return Result.TOO_FAR;
        }
        if (occupied) {
            return Result.OCCUPIED;
        }
        if (used >= capacity) {
            return Result.NO_CAPACITY;
        }
        return physicalSurge ? Result.BOUND_BLOCKED : Result.BOUND;
    }
}
