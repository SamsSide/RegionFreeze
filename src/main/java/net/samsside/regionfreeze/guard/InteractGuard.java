package net.samsside.regionfreeze.guard;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.samsside.regionfreeze.flag.FlagState;

/**
 * Decides what to do with a right-click on a block, and rate-limits the "denied" message per player.
 * Generic in the block type so it tests without a server. The only shared mutable state is the
 * cooldown map, updated atomically per key (worlds may tick on separate threads).
 */
public final class InteractGuard {

    public enum Decision {
        /** Leave the interaction alone. */
        ALLOW,
        /** Block the interaction, do not message (inside the cooldown). */
        DENY_SILENT,
        /** Block the interaction and tell the player. */
        DENY_NOTIFY
    }

    private final LongSupplier clock;
    private final ConcurrentHashMap<UUID, Long> lastNotified = new ConcurrentHashMap<>();

    /** @param clock milliseconds; use a monotonic source in production */
    public InteractGuard(LongSupplier clock) {
        this.clock = clock;
    }

    /**
     * Order: not a right-click on a block, already denied, type not listed, or bypass all return
     * {@link Decision#ALLOW} without calling {@code flag}; a flag that is not DENY allows; otherwise the
     * click is denied, notifying only when {@code cooldownMs} has passed since the last notification.
     */
    public <T> Decision decide(UUID player, boolean rightClickBlock, boolean alreadyDenied, T type,
                               Set<T> listed, boolean hasBypass, Supplier<FlagState> flag, long cooldownMs) {
        if (!rightClickBlock || alreadyDenied || !listed.contains(type) || hasBypass) {
            return Decision.ALLOW;
        }
        if (flag.get() != FlagState.DENY) {
            return Decision.ALLOW;
        }
        long now = clock.getAsLong();
        boolean[] notify = new boolean[1];
        lastNotified.compute(player, (id, last) -> {
            if (last == null || now - last >= cooldownMs) {
                notify[0] = true;
                return now;
            }
            return last;
        });
        return notify[0] ? Decision.DENY_NOTIFY : Decision.DENY_SILENT;
    }

    /** Drops a player's cooldown (call on quit). */
    public void forget(UUID player) {
        lastNotified.remove(player);
    }
}
