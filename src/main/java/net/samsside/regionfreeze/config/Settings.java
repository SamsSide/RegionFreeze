package net.samsside.regionfreeze.config;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import org.bukkit.Material;

/**
 * Immutable snapshot of config.yml. Listeners read one volatile reference to it, so it is swapped
 * whole on reload.
 *
 * @param physicsMaterials  blocks that ignore block updates where freeze-physics is deny
 * @param interactMaterials blocks players cannot right-click where freeze-interact is deny
 * @param messageCooldownMs minimum time between two interact-denied messages to one player
 * @param debug             log each cancelled interaction
 */
public record Settings(Set<Material> physicsMaterials, Set<Material> interactMaterials,
                       long messageCooldownMs, boolean debug) {

    public Settings {
        physicsMaterials = freeze(physicsMaterials);
        interactMaterials = freeze(interactMaterials);
    }

    private static Set<Material> freeze(Collection<Material> source) {
        if (source == null || source.isEmpty()) {
            return Collections.unmodifiableSet(EnumSet.noneOf(Material.class));
        }
        return Collections.unmodifiableSet(EnumSet.copyOf(source));
    }
}
