package net.samsside.regionfreeze.flag;

/** Result of a flag query, free of WorldGuard types so listeners and tests never import them. */
public enum FlagState {
    /** The flag applies here: freeze or block. */
    DENY,
    /** The flag is explicitly allowed here. */
    ALLOW,
    /**
     * The flag is unavailable (failed to register), or a reused StateFlag from another plugin has no
     * default. Our own flags default to ALLOW, so WorldGuard returns ALLOW where no region sets them.
     */
    UNSET
}
