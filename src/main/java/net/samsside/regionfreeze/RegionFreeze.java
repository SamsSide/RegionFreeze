package net.samsside.regionfreeze;

import org.bukkit.plugin.java.JavaPlugin;

public final class RegionFreeze extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("Enabled RegionFreeze " + getPluginMeta().getVersion());
    }

    @Override
    public void onDisable() {
        getLogger().info("Disabled RegionFreeze");
    }
}
