package net.samsside.regionfreeze.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MessagesTest {

    private final List<LogRecord> logged = new ArrayList<>();
    private Messages messages;

    @BeforeEach
    void setUp() throws Exception {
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
        Map<String, String> values = new HashMap<>();
        try (Reader r = new InputStreamReader(
                MessagesTest.class.getClassLoader().getResourceAsStream("messages.yml"), StandardCharsets.UTF_8)) {
            YamlConfiguration y = new YamlConfiguration();
            y.load(r);
            for (String key : y.getKeys(false)) {
                if (y.isString(key)) {
                    values.put(key, y.getString(key));
                }
            }
        }
        values.put("legacy", "&aHi");
        values.put("say", "<prefix>Hello <name>");
        values.put("off", "");
        messages = Messages.of(values, log);
    }

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    @Test
    void prefixIsSubstitutedFromTheBundledDefaults() {
        assertTrue(plain(messages.render("no-permission")).startsWith("[RegionFreeze] "));
    }

    @Test
    void legacyAmpersandCodeRendersGreen() {
        Component c = messages.render("legacy");
        NamedTextColor colour = null;
        for (Component part : c.iterable(net.kyori.adventure.text.ComponentIteratorType.DEPTH_FIRST)) {
            if (part instanceof TextComponent t && t.content().equals("Hi")) {
                colour = (NamedTextColor) t.color();
            }
        }
        assertEquals(NamedTextColor.GREEN, colour);
        assertEquals("Hi", plain(c));
    }

    @Test
    void missingKeyRendersTheKeyNameAndWarnsOnce() {
        assertEquals("nope", messages.raw("nope"));
        assertEquals("nope", plain(messages.render("nope")));
        assertEquals(1, logged.stream().filter(r -> r.getLevel() == Level.WARNING).count());
        assertTrue(logged.get(0).getMessage().contains("nope"));
    }

    @Test
    void unparsedPlaceholderValueStaysLiteral() {
        Component c = messages.render("say", Placeholder.unparsed("name", "&cX<red>"));
        assertEquals("[RegionFreeze] Hello &cX<red>", plain(c));
    }

    @Test
    void emptyValueSendsNothingAndNonEmptyDoes() {
        int[] calls = new int[1];
        CommandSender sender = (CommandSender) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {CommandSender.class}, (proxy, method, args) -> {
                    if (method.getName().startsWith("sendMessage")) {
                        calls[0]++;
                    }
                    return null;
                });
        messages.send(sender, "off");
        assertEquals(0, calls[0]);
        messages.send(sender, "legacy");
        assertEquals(1, calls[0]);
    }

    @Test
    void emptyValueSendsNoActionBar() {
        int[] calls = new int[1];
        Player player = (Player) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {Player.class}, (proxy, method, args) -> {
                    if (method.getName().equals("sendActionBar")) {
                        calls[0]++;
                    }
                    return null;
                });
        messages.sendActionBar(player, "off");
        assertEquals(0, calls[0]);
        messages.sendActionBar(player, "interact-denied");
        assertEquals(1, calls[0]);
    }
}
