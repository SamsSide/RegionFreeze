package net.samsside.regionfreeze.flag;

import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * The two WorldGuard flags this plugin owns. Call {@link #register(Logger)} from {@code onLoad()}:
 * WorldGuard locks its flag registry once it has enabled. A flag that could not be registered or
 * reused stays {@code null} and only that feature is disabled.
 */
public final class FreezeFlags {

    public static final String PHYSICS_NAME = "freeze-physics";
    public static final String INTERACT_NAME = "freeze-interact";

    private final @Nullable StateFlag physics;
    private final @Nullable StateFlag interact;

    private FreezeFlags(@Nullable StateFlag physics, @Nullable StateFlag interact) {
        this.physics = physics;
        this.interact = interact;
    }

    /** Registers both flags (default allow, so unset means vanilla). Never throws for a registry problem. */
    public static FreezeFlags register(Logger log) {
        FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
        StateFlag physics = registerOne(registry, log, PHYSICS_NAME, "physics freezing");
        StateFlag interact = registerOne(registry, log, INTERACT_NAME, "interact blocking");

        List<String> names = new ArrayList<>(2);
        if (physics != null) names.add(PHYSICS_NAME);
        if (interact != null) names.add(INTERACT_NAME);
        if (!names.isEmpty()) {
            log.info("Registered WorldGuard flags: " + String.join(", ", names));
        }
        return new FreezeFlags(physics, interact);
    }

    private static @Nullable StateFlag registerOne(FlagRegistry registry, Logger log, String name, String feature) {
        StateFlag flag = new StateFlag(name, true);
        try {
            registry.register(flag);
            return flag;
        } catch (FlagConflictException e) {
            Flag<?> existing = registry.get(name);
            if (existing instanceof StateFlag state) {
                log.warning("Flag '" + name + "' already registered by another plugin; reusing it");
                return state;
            }
            String type = existing == null ? "an unknown type" : existing.getClass().getSimpleName();
            log.severe("Flag '" + name + "' is already registered by another plugin as " + type
                    + "; " + feature + " is disabled");
            return null;
        } catch (IllegalStateException e) {
            log.severe("Flags must be registered at server start — restart the server; "
                    + feature + " is disabled");
            return null;
        }
    }

    /** The {@code freeze-physics} flag, or null when it is unavailable. */
    public @Nullable StateFlag physics() {
        return physics;
    }

    /** The {@code freeze-interact} flag, or null when it is unavailable. */
    public @Nullable StateFlag interact() {
        return interact;
    }
}
