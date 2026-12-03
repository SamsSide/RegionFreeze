package net.samsside.regionfreeze.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Shared load step for config.yml and messages.yml: create, parse, merge, back up, save. */
final class YamlFiles {

    private YamlFiles() {
    }

    /**
     * Returns the admin's file merged with the bundled defaults. A file that cannot be parsed throws
     * and is left untouched on disk.
     */
    static YamlConfiguration loadMerged(JavaPlugin plugin, String name)
            throws IOException, InvalidConfigurationException {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            plugin.saveResource(name, false);
            plugin.getLogger().info("Created default " + name);
        }

        YamlConfiguration user = new YamlConfiguration();
        user.options().parseComments(true);
        parse(user, file, name);

        YamlConfiguration defaults = bundled(plugin, name);
        int before = user.getInt(YamlMerger.VERSION_KEY, 0);
        YamlMerger.Result result = YamlMerger.mergeCounting(user, defaults);
        if (result.changed()) {
            backup(file.toPath(), name, before, plugin.getLogger());
            user.save(file);
            plugin.getLogger().info(mergeLog(name, result.added(), before, user.getInt(YamlMerger.VERSION_KEY)));
        }
        return user;
    }

    /** Loads {@code file} into {@code target}; any failure is rethrown with the file name in front. */
    static void parse(YamlConfiguration target, File file, String name)
            throws IOException, InvalidConfigurationException {
        try {
            target.load(file);
        } catch (InvalidConfigurationException e) {
            throw new InvalidConfigurationException(name + ": " + e.getMessage(), e);
        } catch (IOException e) {
            throw new IOException(name + ": " + e.getMessage(), e);
        }
    }

    /** The INFO line after a merge; the version suffix only appears when the version changed. */
    static String mergeLog(String name, int added, int from, int to) {
        String text = "Merged " + added + " new key(s) into " + name;
        return from == to ? text : text + " (config-version " + from + " -> " + to + ")";
    }

    /** Copies the admin's file to {@code <name>.v<before>.bak} once; a failure warns and carries on. */
    static void backup(Path file, String name, int before, Logger log) {
        Path backup = file.resolveSibling(name + ".v" + before + ".bak");
        try {
            if (!Files.exists(backup)) {
                Files.copy(file, backup);
            }
        } catch (IOException e) {
            log.log(Level.WARNING, "Could not back up " + name + " to " + backup + "; continuing without it", e);
        }
    }

    static YamlConfiguration bundled(JavaPlugin plugin, String name)
            throws IOException, InvalidConfigurationException {
        try (InputStream in = plugin.getResource(name)) {
            if (in == null) {
                throw new IOException("Bundled " + name + " is missing from the jar");
            }
            YamlConfiguration defaults = new YamlConfiguration();
            defaults.options().parseComments(true);
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                defaults.load(reader);
            }
            return defaults;
        }
    }
}
