package io.github.azenenen.burfinal.integration;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Only load this class if WorldGuard is installed. */
final class WorldGuardHook implements Regions {

    private final StateFlag bosses;
    private final StateFlag blocks;
    private final StateFlag hazards;

    private WorldGuardHook(StateFlag bosses, StateFlag blocks, StateFlag hazards) {
        this.bosses = bosses;
        this.blocks = blocks;
        this.hazards = hazards;
    }

    /** Adds the region flags. WorldGuard only accepts that before it is enabled. */
    static Regions register() {
        return new WorldGuardHook(flag("burfinal-bosses"), flag("burfinal-blocks"), flag("burfinal-hazards"));
    }

    private static StateFlag flag(String name) {
        var registry = WorldGuard.getInstance().getFlagRegistry();
        try {
            var flag = new StateFlag(name, true);
            registry.register(flag);
            return flag;
        } catch (FlagConflictException | IllegalStateException exception) {
            // The flag is already there if the plugin was loaded a second time.
            if (registry.get(name) instanceof StateFlag flag) {
                return flag;
            }
            throw new IllegalStateException("The region flag " + name + " could not be added", exception);
        }
    }

    private static boolean allows(Location location, LocalPlayer player, StateFlag flag) {
        return WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery().getApplicableRegions(BukkitAdapter.adapt(location)).testState(player, flag);
    }

    @Override
    public boolean allowsBosses(Location location) {
        return allows(location, null, bosses);
    }

    @Override
    public boolean allowsBlocks(Location location) {
        return allows(location, null, blocks);
    }

    @Override
    public boolean allowsHazards(Player player) {
        return allows(player.getLocation(), WorldGuardPlugin.inst().wrapPlayer(player), hazards);
    }
}
