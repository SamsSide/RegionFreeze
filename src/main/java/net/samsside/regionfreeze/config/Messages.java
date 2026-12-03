package net.samsside.regionfreeze.config;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Renders messages.yml keys. Values are MiniMessage with legacy {@code &} codes also accepted;
 * {@code <prefix>} is available in every message; an empty value means "send nothing".
 *
 * <p>Pass player-supplied text only through {@code Placeholder.unparsed}.
 */
public final class Messages {

    static final String FILE = "messages.yml";

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final Map<String, String> values;
    private final Logger log;
    private final Set<String> warned = ConcurrentHashMap.newKeySet();

    private Messages(Map<String, String> values, Logger log) {
        this.values = Collections.unmodifiableMap(values);
        this.log = log;
    }

    /** For tests: build from an in-memory map. */
    static Messages of(Map<String, String> values, Logger log) {
        return new Messages(new HashMap<>(values), log);
    }

    public static Messages load(JavaPlugin plugin) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = YamlFiles.loadMerged(plugin, FILE);
        Map<String, String> values = new HashMap<>();
        for (String key : yaml.getKeys(false)) {
            if (yaml.isString(key)) {
                values.put(key, yaml.getString(key));
            }
        }
        return new Messages(values, plugin.getLogger());
    }

    /** The raw configured text, or the key name (with one WARNING per key) when it is missing. */
    public String raw(String key) {
        String value = values.get(key);
        if (value == null) {
            if (warned.add(key)) {
                log.warning("Missing message key '" + key + "' in messages.yml");
            }
            return key;
        }
        return value;
    }

    public Component render(String key, TagResolver... extra) {
        return renderRaw(raw(key), extra);
    }

    /** A pre-rendered fragment for use as a parsed placeholder, e.g. the {@code <result>} words. */
    public TagResolver fragment(String placeholder, String key) {
        return Placeholder.parsed(placeholder, LegacyText.toMiniMessage(raw(key)));
    }

    public void send(CommandSender to, String key, TagResolver... extra) {
        String raw = raw(key);
        if (raw.isEmpty()) {
            return;
        }
        to.sendMessage(renderRaw(raw, extra));
    }

    public void sendActionBar(Player to, String key, TagResolver... extra) {
        String raw = raw(key);
        if (raw.isEmpty()) {
            return;
        }
        to.sendActionBar(renderRaw(raw, extra));
    }

    private Component renderRaw(String raw, TagResolver... extra) {
        TagResolver prefix = Placeholder.parsed("prefix", LegacyText.toMiniMessage(values.getOrDefault("prefix", "")));
        return MINI.deserialize(LegacyText.toMiniMessage(raw), TagResolver.resolver(prefix, TagResolver.resolver(extra)));
    }
}
