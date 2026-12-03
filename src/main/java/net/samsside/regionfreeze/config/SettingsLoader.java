package net.samsside.regionfreeze.config;

import java.io.IOException;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** Builds a {@link Settings} snapshot from config.yml. Throws on bad YAML; the caller keeps the old one. */
public final class SettingsLoader {

    static final String FILE = "config.yml";
    static final long DEFAULT_COOLDOWN_MS = 1000L;

    private SettingsLoader() {
    }

    public static Settings load(JavaPlugin plugin) throws IOException, InvalidConfigurationException {
        Logger log = plugin.getLogger();
        YamlConfiguration yaml = YamlFiles.loadMerged(plugin, FILE);

        Set<Material> physics = parseMaterials(yaml, "physics.materials", log);
        Set<Material> interact = parseMaterials(yaml, "interact.materials", log);

        long cooldown = cooldown(yaml.get("interact.message-cooldown-ms"), log);
        boolean debug = yaml.getBoolean("debug", false);

        Settings settings = new Settings(physics, interact, cooldown, debug);
        log.info("Loaded " + settings.physicsMaterials().size() + " physics and "
                + settings.interactMaterials().size() + " interact block types");
        return settings;
    }

    /** A missing value is the default; a negative or non-numeric one warns and uses the default. */
    static long cooldown(Object value, Logger log) {
        if (value == null) {
            return DEFAULT_COOLDOWN_MS;
        }
        if (value instanceof Number number && number.longValue() >= 0) {
            return number.longValue();
        }
        log.warning("interact.message-cooldown-ms must be >= 0 — using 1000");
        return DEFAULT_COOLDOWN_MS;
    }

    private static Set<Material> parseMaterials(YamlConfiguration yaml, String path, Logger log) {
        return MaterialListParser.parse(
                yaml.getStringList(path),
                SettingsLoader::blockByName,
                SettingsLoader::blocksByTag,
                entry -> log.warning("Unknown material or tag '" + entry + "' in " + path + " — skipped"));
    }

    private static Optional<Material> blockByName(String name) {
        return Optional.ofNullable(Material.matchMaterial(name))
                .filter(m -> !m.isLegacy() && m.isBlock());
    }

    private static Optional<Collection<Material>> blocksByTag(String key) {
        return Optional.ofNullable(NamespacedKey.fromString(key))
                .map(k -> Bukkit.getTag(Tag.REGISTRY_BLOCKS, k, Material.class))
                .<Collection<Material>>map(Tag::getValues);
    }
}
