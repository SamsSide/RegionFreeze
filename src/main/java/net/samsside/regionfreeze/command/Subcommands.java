package net.samsside.regionfreeze.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** The sub-commands of /regionfreeze, in help and tab-complete order. Single source for both. */
public final class Subcommands {

    public static final String RELOAD = "reload";
    public static final String CHECK = "check";

    private Subcommands() {
    }

    /** The sub-commands the sender may run whose name starts with {@code prefix} (case-insensitive). */
    public static List<String> visible(Predicate<String> hasPermission, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>(2);
        if (hasPermission.test(Permissions.RELOAD) && RELOAD.startsWith(lower)) {
            out.add(RELOAD);
        }
        if (hasPermission.test(Permissions.CHECK) && CHECK.startsWith(lower)) {
            out.add(CHECK);
        }
        return out;
    }
}
