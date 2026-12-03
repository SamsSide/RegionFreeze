package net.samsside.regionfreeze.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.samsside.regionfreeze.config.Messages;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

/** Routing order of /regionfreeze for senders who lack a node. No server needed: the sender is a Proxy. */
class RegionFreezeCommandTest {

    private final Messages messages = Messages.of(Map.of(
            "prefix", "",
            "no-permission", "NOPERM",
            "unknown-subcommand", "UNKNOWN",
            "help-header", "HEADER",
            "help-reload", "HELP-RELOAD",
            "help-check", "HELP-CHECK"), Logger.getAnonymousLogger());
    private final List<String> sent = new ArrayList<>();

    // plugin, query and the settings supplier are never reached on these paths
    private final RegionFreezeCommand command = new RegionFreezeCommand(null, null, () -> null,
            () -> messages, (settings, msgs) -> {
            });

    private CommandSender sender(Set<String> nodes) {
        return (CommandSender) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {CommandSender.class}, (proxy, method, args) -> {
                    if (method.getName().equals("hasPermission") && args[0] instanceof String node) {
                        return nodes.contains(node);
                    }
                    if (method.getName().equals("sendMessage") && args != null && args[0] instanceof Component c) {
                        sent.add(PlainTextComponentSerializer.plainText().serialize(c));
                    }
                    return method.getReturnType() == boolean.class ? Boolean.FALSE : null;
                });
    }

    private void run(Set<String> nodes, String... args) {
        assertTrue(command.onCommand(sender(nodes), null, "regionfreeze", args));
    }

    @Test
    void reloadWithOnlyUseIsNoPermission() {
        run(Set.of(Permissions.USE), "reload");
        assertEquals(List.of("NOPERM"), sent);
    }

    @Test
    void checkWithOnlyUseIsNoPermission() {
        run(Set.of(Permissions.USE), "check");
        assertEquals(List.of("NOPERM"), sent);
    }

    @Test
    void noNodesIsNoPermissionForEverything() {
        run(Set.of());
        run(Set.of(), "reload");
        run(Set.of(), "bogus");
        assertEquals(List.of("NOPERM", "NOPERM", "NOPERM"), sent);
    }

    @Test
    void helpListsOnlyWhatTheSenderMayUse() {
        run(Set.of(Permissions.USE, Permissions.CHECK));
        assertEquals(List.of("HEADER", "HELP-CHECK"), sent);
    }

    @Test
    void unknownSubcommandNeedsUse() {
        run(Set.of(Permissions.USE), "bogus");
        assertEquals(List.of("UNKNOWN"), sent);
    }

    @Test
    void tabCompleteIsEmptyWithoutUse() {
        CommandSender nobody = sender(Set.of());
        assertEquals(List.of(), command.onTabComplete(nobody, null, "regionfreeze", new String[] {""}));
        CommandSender onlySubs = sender(Set.of(Permissions.RELOAD, Permissions.CHECK));
        assertEquals(List.of(), command.onTabComplete(onlySubs, null, "regionfreeze", new String[] {""}));
    }

    @Test
    void tabCompleteFiltersByPermissionAndPrefix() {
        CommandSender s = sender(Set.of(Permissions.USE, Permissions.CHECK));
        assertEquals(List.of("check"), command.onTabComplete(s, null, "regionfreeze", new String[] {""}));
        assertEquals(List.of(), command.onTabComplete(s, null, "regionfreeze", new String[] {"re"}));
        assertEquals(List.of(), command.onTabComplete(s, null, "regionfreeze", new String[] {"check", ""}));
    }
}
