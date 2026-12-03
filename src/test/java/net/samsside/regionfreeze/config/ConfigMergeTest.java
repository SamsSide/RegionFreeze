package net.samsside.regionfreeze.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfigMergeTest {

    private static final String DEFAULTS = """
            config-version: 2
            physics:
              materials:
                - "SHORT_GRASS"
            interact:
              materials:
                - "#minecraft:trapdoors"
              message-cooldown-ms: 1000
            debug: false
            """;

    private static YamlConfiguration yaml(String text) throws InvalidConfigurationException {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString(text);
        return y;
    }

    @Test
    void addsMissingKeys() throws Exception {
        YamlConfiguration user = yaml("config-version: 2\ndebug: false\n");
        boolean changed = YamlMerger.merge(user, yaml(DEFAULTS));
        assertTrue(changed);
        assertEquals(List.of("SHORT_GRASS"), user.getStringList("physics.materials"));
        assertEquals(1000L, user.getLong("interact.message-cooldown-ms"));
        assertEquals(List.of("#minecraft:trapdoors"), user.getStringList("interact.materials"));
    }

    @Test
    void keepsUserValues() throws Exception {
        YamlConfiguration user = yaml("""
                config-version: 2
                debug: true
                physics:
                  materials:
                    - "FERN"
                """);
        YamlMerger.merge(user, yaml(DEFAULTS));
        assertTrue(user.getBoolean("debug"));
        assertEquals(List.of("FERN"), user.getStringList("physics.materials"));
    }

    @Test
    void bumpsConfigVersion() throws Exception {
        YamlConfiguration user = yaml("config-version: 1\ndebug: false\n");
        assertTrue(YamlMerger.merge(user, yaml(DEFAULTS)));
        assertEquals(2, user.getInt("config-version"));
    }

    @Test
    void bumpsConfigVersionEvenWhenNoKeyIsMissing() throws Exception {
        YamlConfiguration user = yaml(DEFAULTS.replace("config-version: 2", "config-version: 1"));
        assertTrue(YamlMerger.merge(user, yaml(DEFAULTS)));
        assertEquals(2, user.getInt("config-version"));
    }

    @Test
    void noChangeReturnsFalse() throws Exception {
        YamlConfiguration user = yaml(DEFAULTS);
        assertFalse(YamlMerger.merge(user, yaml(DEFAULTS)));
        assertEquals(2, user.getInt("config-version"));
    }

    @Test
    void newerUserVersionIsNotLowered() throws Exception {
        YamlConfiguration user = yaml(DEFAULTS.replace("config-version: 2", "config-version: 9"));
        assertFalse(YamlMerger.merge(user, yaml(DEFAULTS)));
        assertEquals(9, user.getInt("config-version"));
    }

    @Test
    void userEmptyListIsKept() throws Exception {
        YamlConfiguration user = yaml("""
                config-version: 2
                physics:
                  materials: []
                """);
        YamlMerger.merge(user, yaml(DEFAULTS));
        assertTrue(user.getStringList("physics.materials").isEmpty());
    }
}
