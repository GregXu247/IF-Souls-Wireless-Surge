package dev.ifsoulswirelesssurge.surge;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Wireless surges loaded on the client (for the binding overlay and particles). No client-only
 * imports, so the block entity can reference it on both sides; only touched on the client thread.
 */
public final class ClientSurgeTracker {
    private static final Set<WirelessSurgeBlockEntity> LOADED = Collections.newSetFromMap(new WeakHashMap<>());

    private ClientSurgeTracker() {
    }

    static void add(WirelessSurgeBlockEntity surge) {
        LOADED.add(surge);
    }

    static void remove(WirelessSurgeBlockEntity surge) {
        LOADED.remove(surge);
    }

    /** Snapshot; callers must still check {@code isRemoved()} and the level. */
    public static WirelessSurgeBlockEntity[] loaded() {
        return LOADED.toArray(WirelessSurgeBlockEntity[]::new);
    }
}
