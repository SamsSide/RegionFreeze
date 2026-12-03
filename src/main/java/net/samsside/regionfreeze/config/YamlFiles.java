package net.samsside.regionfreeze.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
        user.load(file);

        YamlConfiguration defaults = bundled(plugin, name);
        int before = user.getInt(YamlMerger.VERSION_KEY, 0);
        YamlMerger.Result result = YamlMerger.mergeCounting(user, defaults);
        if (result.changed()) {
            Path backup = file.toPath().resolveSibling(name + ".v" + before + ".bak");
            if (!Files.exists(backup)) {
                Files.copy(file.toPath(), backup);
            }
            user.save(file);
            plugin.getLogger().info("Merged " + result.added() + " new key(s) into " + name
                    + " (config-version " + before + " -> " + user.getInt(YamlMerger.VERSION_KEY) + ")");
        }
        return user;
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
