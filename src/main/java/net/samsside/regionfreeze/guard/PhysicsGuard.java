package net.samsside.regionfreeze.guard;

import java.util.Set;
import java.util.function.Supplier;
import net.samsside.regionfreeze.flag.FlagState;

/** Decides whether a block update is cancelled. Generic in the block type so it tests without a server. */
public final class PhysicsGuard {

    private PhysicsGuard() {
    }

    /**
     * True when {@code type} is listed and the flag says deny. The flag supplier is only called for a
     * listed type, so unlisted blocks (the vast majority of updates) never reach WorldGuard.
     */
    public static <T> boolean shouldCancel(T type, Set<T> listed, Supplier<FlagState> flag) {
        return listed.contains(type) && flag.get() == FlagState.DENY;
    }
}
