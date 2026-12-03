package net.samsside.regionfreeze.guard;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import net.samsside.regionfreeze.flag.FlagState;
import net.samsside.regionfreeze.guard.InteractGuard.Decision;
import org.junit.jupiter.api.Test;

class InteractGuardTest {

    private static final Set<String> LISTED = Set.of("oak_trapdoor");
    private static final long COOLDOWN = 1000;

    private final AtomicLong now = new AtomicLong(10_000);
    private final InteractGuard guard = new InteractGuard(now::get);
    private final UUID player = UUID.randomUUID();
    private final AtomicInteger queries = new AtomicInteger();

    private Supplier<FlagState> flag(FlagState state) {
        return () -> {
            queries.incrementAndGet();
            return state;
        };
    }

    private Decision click(boolean rightClickBlock, boolean alreadyDenied, String type, boolean bypass,
                           FlagState state) {
        return guard.decide(player, rightClickBlock, alreadyDenied, type, LISTED, bypass, flag(state), COOLDOWN);
    }

    private Decision plainDenyClick() {
        return click(true, false, "oak_trapdoor", false, FlagState.DENY);
    }

    @Test
    void deniesListedRightClickWithoutBypass() {
        assertEquals(Decision.DENY_NOTIFY, plainDenyClick());
        assertEquals(1, queries.get());
    }

    @Test
    void secondClickInsideCooldownIsSilent() {
        plainDenyClick();
        now.addAndGet(500);
        assertEquals(Decision.DENY_SILENT, plainDenyClick());
    }

    @Test
    void afterCooldownNotifiesAgain() {
        plainDenyClick();
        now.addAndGet(1000);
        assertEquals(Decision.DENY_NOTIFY, plainDenyClick());
    }

    @Test
    void bypassAllowsWithoutQuery() {
        assertEquals(Decision.ALLOW, click(true, false, "oak_trapdoor", true, FlagState.DENY));
        assertEquals(0, queries.get());
    }

    @Test
    void leftClickAllowsWithoutQuery() {
        assertEquals(Decision.ALLOW, click(false, false, "oak_trapdoor", false, FlagState.DENY));
        assertEquals(0, queries.get());
    }

    @Test
    void alreadyDeniedAllowsWithoutQuery() {
        assertEquals(Decision.ALLOW, click(true, true, "oak_trapdoor", false, FlagState.DENY));
        assertEquals(0, queries.get());
    }

    @Test
    void unlistedAllowsWithoutQuery() {
        assertEquals(Decision.ALLOW, click(true, false, "stone", false, FlagState.DENY));
        assertEquals(0, queries.get());
    }

    @Test
    void flagNotDenyAllows() {
        assertEquals(Decision.ALLOW, click(true, false, "oak_trapdoor", false, FlagState.ALLOW));
        assertEquals(Decision.ALLOW, click(true, false, "oak_trapdoor", false, FlagState.UNSET));
        assertEquals(2, queries.get());
    }

    @Test
    void forgetResetsCooldown() {
        plainDenyClick();
        now.addAndGet(100);
        guard.forget(player);
        assertEquals(Decision.DENY_NOTIFY, plainDenyClick());
    }

    @Test
    void zeroCooldownNotifiesEveryClickEvenAtTheSameClockValue() {
        assertEquals(Decision.DENY_NOTIFY,
                guard.decide(player, true, false, "oak_trapdoor", LISTED, false, flag(FlagState.DENY), 0));
        assertEquals(Decision.DENY_NOTIFY,
                guard.decide(player, true, false, "oak_trapdoor", LISTED, false, flag(FlagState.DENY), 0));
    }
}
