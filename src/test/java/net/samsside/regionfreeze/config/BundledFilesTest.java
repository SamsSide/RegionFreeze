package net.samsside.regionfreeze.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class BundledFilesTest {

    private static YamlConfiguration bundled(String name) throws Exception {
        try (Reader r = new InputStreamReader(
                BundledFilesTest.class.getClassLoader().getResourceAsStream(name), StandardCharsets.UTF_8)) {
            YamlConfiguration y = new YamlConfiguration();
            y.load(r);
            return y;
        }
    }

    @Test
    void configDefaults() throws Exception {
        YamlConfiguration c = bundled("config.yml");
        assertEquals(1, c.getInt("config-version"));
        assertEquals(15, c.getStringList("physics.materials").size());
        assertTrue(c.getStringList("physics.materials").contains("#minecraft:saplings"));
        assertEquals(List.of("#minecraft:trapdoors"), c.getStringList("interact.materials"));
        assertEquals(1000L, c.getLong("interact.message-cooldown-ms"));
        assertFalse(c.getBoolean("debug", true));
    }

    @Test
    void pluginYmlParsesAndDeclaresTheEntryPoint() throws Exception {
        // An unquoted ": " in the description made Paper reject the jar on Testing (2026-12-03).
        YamlConfiguration p = bundled("plugin.yml");
        assertEquals("RegionFreeze", p.getString("name"));
        assertEquals("net.samsside.regionfreeze.RegionFreeze", p.getString("main"));
        assertTrue(p.getString("description", "").contains("freeze block updates"));
        assertTrue(p.getStringList("depend").contains("WorldGuard"));
    }

    @Test
    void messagesHaveEveryKey() throws Exception {
        YamlConfiguration m = bundled("messages.yml");
        assertEquals(1, m.getInt("config-version"));
        for (String key : List.of("prefix", "no-permission", "unknown-subcommand", "help-header", "help-reload",
                "help-check", "reload-success", "reload-failed", "player-only", "check-no-block", "check-header",
                "check-physics", "check-interact", "check-bypass", "interact-denied", "value-deny", "value-allow",
                "value-unset", "value-yes", "value-no", "result-frozen", "result-not-frozen", "result-blocked",
                "result-not-blocked")) {
            assertTrue(m.isString(key), "missing message " + key);
        }
        assertEquals("<gray>[<aqua>RegionFreeze</aqua>]</gray> ", m.getString("prefix"));
    }
}
