package net.samsside.regionfreeze.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CommandTest {

    private static final Set<String> BOTH = Set.of("regionfreeze.reload", "regionfreeze.check");

    @Test
    void noPermsShowsNothing() {
        assertEquals(List.of(), Subcommands.visible(node -> false, ""));
    }

    @Test
    void reloadOnly() {
        assertEquals(List.of("reload"), Subcommands.visible("regionfreeze.reload"::equals, ""));
    }

    @Test
    void checkOnly() {
        assertEquals(List.of("check"), Subcommands.visible("regionfreeze.check"::equals, ""));
    }

    @Test
    void bothInOrder() {
        assertEquals(List.of("reload", "check"), Subcommands.visible(BOTH::contains, ""));
    }

    @Test
    void prefixFilterCaseInsensitive() {
        assertEquals(List.of("reload"), Subcommands.visible(BOTH::contains, "RE"));
        assertEquals(List.of("check"), Subcommands.visible(BOTH::contains, "Ch"));
        assertEquals(List.of(), Subcommands.visible(BOTH::contains, "x"));
    }
}
