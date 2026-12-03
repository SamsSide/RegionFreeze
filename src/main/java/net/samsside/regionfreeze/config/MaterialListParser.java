package net.samsside.regionfreeze.config;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Turns the admin's list of block names and {@code #tags} into a set of {@code T}. Generic over the
 * element type and the two lookups so it runs without a server (the real lookups use
 * {@code Material} and block tags, see {@link SettingsLoader}).
 */
public final class MaterialListParser {

    private static final String DEFAULT_NAMESPACE = "minecraft:";

    private MaterialListParser() {
    }

    /**
     * @param entries raw config entries; {@code null} and blank ones are skipped silently
     * @param byName  resolves an upper-case name with no {@code minecraft:} prefix
     * @param byTag   resolves a lower-case namespaced tag key such as {@code minecraft:flowers}
     * @param warn    receives the trimmed entry that matched nothing (it is skipped)
     * @return an unmodifiable set
     */
    public static <T> Set<T> parse(List<String> entries,
                                   Function<String, Optional<T>> byName,
                                   Function<String, Optional<Collection<T>>> byTag,
                                   Consumer<String> warn) {
        Set<T> result = new LinkedHashSet<>();
        if (entries == null) {
            return Collections.unmodifiableSet(result);
        }
        for (String raw : entries) {
            if (raw == null) {
                continue;
            }
            String entry = raw.trim();
            if (entry.isEmpty()) {
                continue;
            }
            if (entry.startsWith("#")) {
                String key = entry.substring(1).trim().toLowerCase(Locale.ROOT);
                if (key.indexOf(':') < 0) {
                    key = DEFAULT_NAMESPACE + key;
                }
                Optional<Collection<T>> members = byTag.apply(key);
                if (members.isEmpty() || members.get().isEmpty()) {
                    warn.accept(entry);
                } else {
                    result.addAll(members.get());
                }
            } else {
                String name = entry;
                if (name.regionMatches(true, 0, DEFAULT_NAMESPACE, 0, DEFAULT_NAMESPACE.length())) {
                    name = name.substring(DEFAULT_NAMESPACE.length());
                }
                Optional<T> found = byName.apply(name.toUpperCase(Locale.ROOT));
                if (found.isEmpty()) {
                    warn.accept(entry);
                } else {
                    result.add(found.get());
                }
            }
        }
        return Collections.unmodifiableSet(result);
    }
}
