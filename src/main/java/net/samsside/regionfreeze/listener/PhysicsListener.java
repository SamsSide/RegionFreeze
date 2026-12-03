package net.samsside.regionfreeze.listener;

import java.util.function.Supplier;
import net.samsside.regionfreeze.config.Settings;
import net.samsside.regionfreeze.flag.FlagQuery;
import net.samsside.regionfreeze.guard.PhysicsGuard;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPhysicsEvent;

/** Cancels block updates for listed blocks inside regions where freeze-physics is deny. */
public final class PhysicsListener implements Listener {

    private final Supplier<Settings> settings;
    private final FlagQuery query;

    public PhysicsListener(Supplier<Settings> settings, FlagQuery query) {
        this.settings = settings;
        this.query = query;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPhysics(BlockPhysicsEvent e) {
        Block block = e.getBlock();
        Material type = block.getType();
        var listed = settings.get().physicsMaterials();
        // Hot path: most updates are unlisted. Bail out before any lambda or WorldGuard work.
        if (!listed.contains(type)) {
            return;
        }
        if (PhysicsGuard.shouldCancel(type, listed, () -> query.physicsAt(block.getLocation()))) {
            e.setCancelled(true);
        }
    }
}
