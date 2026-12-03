package net.samsside.regionfreeze.flag;

import org.bukkit.Location;

/** Reads the two RegionFreeze flags at a location. Implementations must be safe to call from any world thread. */
public interface FlagQuery {

    /** State of {@code freeze-physics} at {@code loc}; {@link FlagState#UNSET} when the flag is unavailable. */
    FlagState physicsAt(Location loc);

    /** State of {@code freeze-interact} at {@code loc}; {@link FlagState#UNSET} when the flag is unavailable. */
    FlagState interactAt(Location loc);

    /** True when {@code freeze-physics} is registered and usable. */
    boolean physicsAvailable();

    /** True when {@code freeze-interact} is registered and usable. */
    boolean interactAvailable();
}
