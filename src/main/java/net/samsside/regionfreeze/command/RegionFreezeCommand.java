package net.samsside.regionfreeze.command;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.samsside.regionfreeze.config.Messages;
import net.samsside.regionfreeze.config.Settings;
import net.samsside.regionfreeze.config.SettingsLoader;
import net.samsside.regionfreeze.flag.FlagQuery;
import net.samsside.regionfreeze.flag.FlagState;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Thin router for /regionfreeze: permission first, then sender type, then the work. */
public final class RegionFreezeCommand implements TabExecutor {

    private static final int CHECK_RANGE = 8;

    private final JavaPlugin plugin;
    private final FlagQuery query;
    private final Supplier<Settings> settings;
    private final Supplier<Messages> messages;
    private final BiConsumer<Settings, Messages> swap;

    /**
     * @param swap called on a successful reload with the new settings and messages, to publish both
     */
    public RegionFreezeCommand(JavaPlugin plugin, FlagQuery query, Supplier<Settings> settings,
                               Supplier<Messages> messages, BiConsumer<Settings, Messages> swap) {
        this.plugin = plugin;
        this.query = query;
        this.settings = settings;
        this.messages = messages;
        this.swap = swap;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Messages msg = messages.get();
        if (!sender.hasPermission(Permissions.USE)) {
            msg.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            help(sender, msg);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case Subcommands.RELOAD -> reload(sender, msg);
            case Subcommands.CHECK -> check(sender, msg);
            default -> msg.send(sender, "unknown-subcommand");
        }
        return true;
    }

    private void help(CommandSender sender, Messages msg) {
        msg.send(sender, "help-header");
        for (String sub : Subcommands.visible(sender::hasPermission, "")) {
            msg.send(sender, "help-" + sub);
        }
    }

    private void reload(CommandSender sender, Messages old) {
        if (!sender.hasPermission(Permissions.RELOAD)) {
            old.send(sender, "no-permission");
            return;
        }
        Settings newSettings;
        Messages newMessages;
        try {
            newSettings = SettingsLoader.load(plugin);
            newMessages = Messages.load(plugin);
        } catch (IOException | InvalidConfigurationException | RuntimeException e) {
            plugin.getLogger().log(Level.SEVERE, "Reload failed: " + e.getMessage(), e);
            String error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            old.send(sender, "reload-failed", Placeholder.unparsed("error", error));
            return;
        }
        swap.accept(newSettings, newMessages);
        newMessages.send(sender, "reload-success",
                Placeholder.unparsed("physics", String.valueOf(newSettings.physicsMaterials().size())),
                Placeholder.unparsed("interact", String.valueOf(newSettings.interactMaterials().size())));
    }

    private void check(CommandSender sender, Messages msg) {
        if (!sender.hasPermission(Permissions.CHECK)) {
            msg.send(sender, "no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            msg.send(sender, "player-only");
            return;
        }
        Block block = player.getTargetBlockExact(CHECK_RANGE);
        if (block == null) {
            msg.send(player, "check-no-block");
            return;
        }
        Settings current = settings.get();
        boolean physicsListed = current.physicsMaterials().contains(block.getType());
        boolean interactListed = current.interactMaterials().contains(block.getType());
        FlagState physics = query.physicsAt(block.getLocation());
        FlagState interact = query.interactAt(block.getLocation());

        msg.send(player, "check-header",
                Placeholder.unparsed("block", block.getType().getKey().getKey()),
                Placeholder.unparsed("x", String.valueOf(block.getX())),
                Placeholder.unparsed("y", String.valueOf(block.getY())),
                Placeholder.unparsed("z", String.valueOf(block.getZ())));
        msg.send(player, "check-physics", flagLine(msg, physics, physicsListed,
                "result-frozen", "result-not-frozen"));
        msg.send(player, "check-interact", flagLine(msg, interact, interactListed,
                "result-blocked", "result-not-blocked"));
        if (player.hasPermission(Permissions.BYPASS)) {
            msg.send(player, "check-bypass");
        }
    }

    private static TagResolver flagLine(Messages msg, FlagState state, boolean listed,
                                        String yesKey, String noKey) {
        String flagKey = switch (state) {
            case DENY -> "value-deny";
            case ALLOW -> "value-allow";
            case UNSET -> "value-unset";
        };
        boolean active = listed && state == FlagState.DENY;
        return TagResolver.resolver(
                Placeholder.component("flag", msg.render(flagKey)),
                Placeholder.component("listed", msg.render(listed ? "value-yes" : "value-no")),
                Placeholder.component("result", msg.render(active ? yesKey : noKey)));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(Permissions.USE) || args.length != 1) {
            return List.of();
        }
        return Subcommands.visible(sender::hasPermission, args[0]);
    }
}
