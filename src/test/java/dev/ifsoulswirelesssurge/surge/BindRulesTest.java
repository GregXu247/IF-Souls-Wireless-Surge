package dev.ifsoulswirelesssurge.surge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.ifsoulswirelesssurge.surge.BindRules.Result;
import org.junit.jupiter.api.Test;

class BindRulesTest {
    private static Result decide(boolean boundHere, boolean cant, double distanceSq, boolean occupied, int used,
                                 int capacity, boolean physical) {
        return BindRules.decide(boundHere, cant, distanceSq, 32, occupied, used, capacity, physical);
    }

    @Test
    void freeFaceInRangeBinds() {
        assertEquals(Result.BOUND, decide(false, false, 100, false, 0, 1, false));
    }

    @Test
    void boundFaceUnbindsEvenWhenEverythingElseWouldRefuse() {
        assertEquals(Result.UNBOUND, decide(true, true, 1e9, true, 5, 1, true));
    }

    @Test
    void rangeIsInclusive() {
        assertEquals(Result.BOUND, decide(false, false, 32 * 32, false, 0, 1, false));
        assertEquals(Result.TOO_FAR, decide(false, false, 32 * 32 + 0.01, false, 0, 1, false));
    }

    @Test
    void capacityCountsInstalledSurges() {
        assertEquals(Result.BOUND, decide(false, false, 1, false, 1, 2, false));
        assertEquals(Result.NO_CAPACITY, decide(false, false, 1, false, 2, 2, false));
        assertEquals(Result.NO_CAPACITY, decide(false, false, 1, false, 0, 0, false));
    }

    @Test
    void occupiedBeatsCapacity() {
        assertEquals(Result.OCCUPIED, decide(false, false, 1, true, 2, 2, false));
    }

    @Test
    void cantAccelerateBeatsEverythingButUnbind() {
        assertEquals(Result.CANT_ACCELERATE, decide(false, true, 1e9, true, 2, 2, false));
    }

    @Test
    void physicalSurgeStillBindsButBlocked() {
        assertEquals(Result.BOUND_BLOCKED, decide(false, false, 1, false, 0, 1, true));
    }
}
