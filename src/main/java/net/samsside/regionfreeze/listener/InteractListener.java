package net.samsside.regionfreeze.listener;

import java.util.UUID;
import java.util.function.Supplier;
import java.util.logging.Logger;
import net.samsside.regionfreeze.command.Permissions;
import net.samsside.regionfreeze.config.Messages;
import net.samsside.regionfreeze.config.Settings;
import net.samsside.regionfreeze.flag.FlagQuery;
import net.samsside.regionfreeze.guard.InteractGuard;
import net.samsside.regionfreeze.guard.InteractGuard.Decision;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Blocks right-clicking listed blocks inside regions where freeze-interact is deny. Only the block
 * use is cancelled; {@code useItemInHand} is left as it was. Eating needs sneaking, as in vanilla,
 * and placing against a blocked block may be cancelled by Paper.
 */
public final class InteractListener implements Listener {

    private final Supplier<Settings> settings;
    private final FlagQuery query;
    private final Supplier<Messages> messages;
    private final InteractGuard guard;
    private final Logger log;

    public InteractListener(Supplier<Settings> settings, FlagQuery query, Supplier<Messages> messages,
                            InteractGuard guard, Logger log) {
        this.settings = settings;
        this.query = query;
        this.messages = messages;
        this.guard = guard;
        this.log = log;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = e.getClickedBlock();
        if (block == null) {
            return;
        }
        Settings snapshot = settings.get();
        Player player = e.getPlayer();
        Decision decision = guard.decide(player.getUniqueId(),
                true,
                e.useInteractedBlock() == Event.Result.DENY,
                block.getType(), snapshot.interactMaterials(),
                player.hasPermission(Permissions.BYPASS),
                () -> query.interactAt(block.getLocation()),
                snapshot.messageCooldownMs());
        if (decision == Decision.ALLOW) {
            return;
        }
        e.setUseInteractedBlock(Event.Result.DENY);
        if (decision == Decision.DENY_NOTIFY) {
            messages.get().sendActionBar(player, "interact-denied");
        }
        if (snapshot.debug()) {
            Location at = block.getLocation();
            log.info("Blocked " + player.getName() + " using " + block.getType() + " at "
                    + at.getWorld().getName() + " " + at.getBlockX() + " " + at.getBlockY() + " " + at.getBlockZ());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        guard.forget(id);
    }
}
