package net.samsside.regionfreeze;

import java.io.IOException;
import java.util.logging.Level;
import net.samsside.regionfreeze.command.RegionFreezeCommand;
import net.samsside.regionfreeze.config.Messages;
import net.samsside.regionfreeze.config.Settings;
import net.samsside.regionfreeze.config.SettingsLoader;
import net.samsside.regionfreeze.flag.FlagQuery;
import net.samsside.regionfreeze.flag.FreezeFlags;
import net.samsside.regionfreeze.flag.WorldGuardFlagQuery;
import net.samsside.regionfreeze.guard.InteractGuard;
import net.samsside.regionfreeze.listener.InteractListener;
import net.samsside.regionfreeze.listener.PhysicsListener;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.plugin.java.JavaPlugin;

public final class RegionFreeze extends JavaPlugin {

    private FreezeFlags flags;
    private volatile Settings settings;
    private volatile Messages messages;

    @Override
    public void onLoad() {
        flags = FreezeFlags.register(getLogger());
    }

    @Override
    public void onEnable() {
        try {
            settings = SettingsLoader.load(this);
            messages = Messages.load(this);
        } catch (IOException | InvalidConfigurationException | RuntimeException e) {
            getLogger().log(Level.SEVERE,
                    "Could not load config.yml or messages.yml: " + e.getMessage(), e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Built here, not in onLoad: WorldGuard's region container is only ready once it has enabled.
        FlagQuery query = new WorldGuardFlagQuery(flags);
        if (query.physicsAvailable()) {
            getServer().getPluginManager().registerEvents(new PhysicsListener(() -> settings, query), this);
        }
        if (query.interactAvailable()) {
            getServer().getPluginManager().registerEvents(new InteractListener(() -> settings, query,
                    () -> messages, new InteractGuard(() -> System.nanoTime() / 1_000_000L), getLogger()), this);
        }

        PluginCommand command = getCommand("regionfreeze");
        if (command == null) {
            getLogger().severe("Command 'regionfreeze' missing from plugin.yml; /regionfreeze is unavailable");
        } else {
            RegionFreezeCommand handler = new RegionFreezeCommand(this, query, () -> settings, () -> messages,
                    (newSettings, newMessages) -> {
                        settings = newSettings;
                        messages = newMessages;
                    });
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }
        getLogger().info("Enabled RegionFreeze " + getPluginMeta().getVersion());
    }

    @Override
    public void onDisable() {
        getLogger().info("Disabled RegionFreeze");
    }
}
