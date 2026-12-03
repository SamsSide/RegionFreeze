package net.samsside.regionfreeze.config;

import java.util.List;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Adds the keys a newer bundled file has and the admin's copy lacks. Never overwrites a value the
 * admin set (not even one of a different type) and never merges lists element by element.
 * {@code config-version} is the one plugin-owned key: it is raised to the bundled value.
 */
public final class YamlMerger {

    static final String VERSION_KEY = "config-version";

    /** @param added how many leaf keys were copied in */
    public record Result(boolean changed, int added) {
    }

    private YamlMerger() {
    }

    /** @return true if anything changed (a key was added or {@code config-version} was raised) */
    public static boolean merge(YamlConfiguration user, YamlConfiguration defaults) {
        return mergeCounting(user, defaults).changed();
    }

    public static Result mergeCounting(YamlConfiguration user, YamlConfiguration defaults) {
        int added = mergeSection(defaults, user);
        boolean stamped = false;
        int bundled = defaults.getInt(VERSION_KEY, 1);
        if (user.getInt(VERSION_KEY, 0) < bundled) {
            user.set(VERSION_KEY, bundled);
            stamped = true;
        }
        return new Result(added > 0 || stamped, added);
    }

    private static int mergeSection(ConfigurationSection defaults, ConfigurationSection user) {
        int added = 0;
        for (String key : defaults.getKeys(false)) {
            Object value = defaults.get(key);
            if (!user.isSet(key)) {
                if (value instanceof ConfigurationSection section) {
                    added += copySection(section, user.createSection(key));
                } else {
                    user.set(key, value);
                    added++;
                }
                copyComments(defaults, user, key);
            } else if (value instanceof ConfigurationSection section
                    && user.get(key) instanceof ConfigurationSection userSection) {
                added += mergeSection(section, userSection);
            }
            // scalar, list or type mismatch: the admin's value wins
        }
        return added;
    }

    private static int copySection(ConfigurationSection from, ConfigurationSection to) {
        int copied = 0;
        for (String key : from.getKeys(false)) {
            Object value = from.get(key);
            if (value instanceof ConfigurationSection section) {
                copied += copySection(section, to.createSection(key));
            } else {
                to.set(key, value);
                copied++;
            }
            copyComments(from, to, key);
        }
        return copied;
    }

    private static void copyComments(ConfigurationSection from, ConfigurationSection to, String key) {
        List<String> above = from.getComments(key);
        if (!above.isEmpty()) {
            to.setComments(key, above);
        }
        List<String> inline = from.getInlineComments(key);
        if (!inline.isEmpty()) {
            to.setInlineComments(key, inline);
        }
    }
}
