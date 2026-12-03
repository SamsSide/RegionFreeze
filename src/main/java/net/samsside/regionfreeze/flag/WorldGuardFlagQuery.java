package net.samsside.regionfreeze.flag;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import org.bukkit.Location;
import org.jetbrains.annotations.Nullable;

/**
 * {@link FlagQuery} backed by WorldGuard's region container. Queries use no player subject, so
 * region membership never matters. Holds no mutable state: safe from every world thread.
 */
public final class WorldGuardFlagQuery implements FlagQuery {

    private final @Nullable StateFlag physics;
    private final @Nullable StateFlag interact;
    private final RegionContainer container;

    public WorldGuardFlagQuery(FreezeFlags flags) {
        this.physics = flags.physics();
        this.interact = flags.interact();
        this.container = WorldGuard.getInstance().getPlatform().getRegionContainer();
    }

    @Override
    public FlagState physicsAt(Location loc) {
        return query(loc, physics);
    }

    @Override
    public FlagState interactAt(Location loc) {
        return query(loc, interact);
    }

    @Override
    public boolean physicsAvailable() {
        return physics != null;
    }

    @Override
    public boolean interactAvailable() {
        return interact != null;
    }

    private FlagState query(Location loc, @Nullable StateFlag flag) {
        if (flag == null) {
            return FlagState.UNSET;
        }
        StateFlag.State state = container.createQuery()
                .queryState(BukkitAdapter.adapt(loc), (RegionAssociable) null, flag);
        if (state == null) {
            return FlagState.UNSET;
        }
        return state == StateFlag.State.DENY ? FlagState.DENY : FlagState.ALLOW;
    }
}
