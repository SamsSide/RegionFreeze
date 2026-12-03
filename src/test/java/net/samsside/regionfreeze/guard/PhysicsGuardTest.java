package net.samsside.regionfreeze.guard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.samsside.regionfreeze.flag.FlagState;
import org.junit.jupiter.api.Test;

class PhysicsGuardTest {

    private static final Set<String> LISTED = Set.of("short_grass", "poppy");

    @Test
    void listedAndDenyCancels() {
        assertTrue(PhysicsGuard.shouldCancel("poppy", LISTED, () -> FlagState.DENY));
    }

    @Test
    void listedAndAllowOrUnsetDoesNot() {
        assertFalse(PhysicsGuard.shouldCancel("poppy", LISTED, () -> FlagState.ALLOW));
        assertFalse(PhysicsGuard.shouldCancel("poppy", LISTED, () -> FlagState.UNSET));
    }

    @Test
    void unlistedNeverQueriesFlag() {
        AtomicInteger calls = new AtomicInteger();
        boolean cancel = PhysicsGuard.shouldCancel("stone", LISTED, () -> {
            calls.incrementAndGet();
            return FlagState.DENY;
        });
        assertFalse(cancel);
        assertEquals(0, calls.get());
    }
}
