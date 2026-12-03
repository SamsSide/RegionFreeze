package net.samsside.regionfreeze.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class SettingsLoaderTest {

    private static final String WARNING = "interact.message-cooldown-ms must be >= 0 — using 1000";

    private final List<String> warnings = new ArrayList<>();
    private final Logger log = Logger.getAnonymousLogger();

    SettingsLoaderTest() {
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                warnings.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
    }

    @Test
    void validAndMissingValuesDoNotWarn() {
        assertEquals(250L, SettingsLoader.cooldown(250, log));
        assertEquals(0L, SettingsLoader.cooldown(0, log));
        assertEquals(1000L, SettingsLoader.cooldown(null, log));
        assertTrue(warnings.isEmpty());
    }

    @Test
    void negativeWarnsAndUsesDefault() {
        assertEquals(1000L, SettingsLoader.cooldown(-5, log));
        assertEquals(List.of(WARNING), warnings);
    }

    @Test
    void nonNumericWarnsAndUsesDefault() {
        assertEquals(1000L, SettingsLoader.cooldown("fast", log));
        assertEquals(List.of(WARNING), warnings);
    }
}
