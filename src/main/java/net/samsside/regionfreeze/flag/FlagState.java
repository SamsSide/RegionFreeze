package net.samsside.regionfreeze.flag;

/** Result of a flag query, free of WorldGuard types so listeners and tests never import them. */
public enum FlagState {
    /** The flag applies here: freeze or block. */
    DENY,
    /** The flag is explicitly allowed here. */
    ALLOW,
    /** No region sets the flag (or the flag is unavailable): vanilla behaviour. */
    UNSET
}
