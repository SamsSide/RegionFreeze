package net.samsside.regionfreeze.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class YamlFilesTest {

    @Test
    void mergeLogHasNoVersionSuffixWhenTheVersionIsUnchanged() {
        assertEquals("Merged 3 new key(s) into config.yml", YamlFiles.mergeLog("config.yml", 3, 1, 1));
    }

    @Test
    void mergeLogShowsTheVersionStepWhenItChanged() {
        assertEquals("Merged 2 new key(s) into messages.yml (config-version 1 -> 2)",
                YamlFiles.mergeLog("messages.yml", 2, 1, 2));
    }

    @Test
    void backupCopiesOnceWithTheOldVersionInTheName(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("config.yml");
        Files.writeString(file, "first");
        YamlFiles.backup(file, "config.yml", 1, Logger.getAnonymousLogger());
        Files.writeString(file, "second");
        YamlFiles.backup(file, "config.yml", 1, Logger.getAnonymousLogger());
        assertEquals("first", Files.readString(dir.resolve("config.yml.v1.bak")));
    }

    @Test
    void backupFailureWarnsAndDoesNotThrow(@TempDir Path dir) {
        List<LogRecord> logged = new ArrayList<>();
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                logged.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        Path missing = dir.resolve("does-not-exist.yml");
        assertDoesNotThrow(() -> YamlFiles.backup(missing, "does-not-exist.yml", 1, log));
        assertEquals(1, logged.size());
        assertEquals(Level.WARNING, logged.get(0).getLevel());
        assertTrue(logged.get(0).getMessage().contains("does-not-exist.yml.v1.bak"));
    }

    @Test
    void configVersionCommentSitsDirectlyAboveItsKey() throws Exception {
        for (String name : List.of("config.yml", "messages.yml")) {
            try (Reader r = new InputStreamReader(
                    YamlFilesTest.class.getClassLoader().getResourceAsStream(name), StandardCharsets.UTF_8)) {
                YamlConfiguration y = new YamlConfiguration();
                y.options().parseComments(true);
                y.load(r);
                List<String> comments = y.getComments("config-version");
                assertFalse(comments.isEmpty(), name);
                assertTrue(String.join(" ", comments).contains("Do not edit config-version"), name);
            }
        }
    }

    @Test
    void parseFailureNamesTheFile(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("messages.yml");
        Files.writeString(file, "key: [unclosed\n  - : :\n");
        InvalidConfigurationException e = assertThrows(InvalidConfigurationException.class,
                () -> YamlFiles.parse(new YamlConfiguration(), file.toFile(), "messages.yml"));
        assertTrue(e.getMessage().startsWith("messages.yml: "), e.getMessage());
    }

    @Test
    void readFailureNamesTheFile(@TempDir Path dir) {
        Path missing = dir.resolve("config.yml");
        java.io.IOException e = assertThrows(java.io.IOException.class,
                () -> YamlFiles.parse(new YamlConfiguration(), missing.toFile(), "config.yml"));
        assertTrue(e.getMessage().startsWith("config.yml: "), e.getMessage());
    }
}
