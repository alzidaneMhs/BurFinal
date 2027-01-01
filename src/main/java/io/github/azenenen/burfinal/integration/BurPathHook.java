package io.github.azenenen.burfinal.integration;

import io.github.azenenen.burpath.api.BurPathApi;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Asks BurPath. Only load this class if BurPath is installed. */
final class BurPathHook {

    private BurPathHook() {}

    static boolean ready() {
        return Bukkit.getServicesManager().load(BurPathApi.class) != null;
    }

    /** The complete ID of the Path of a player. */
    static Optional<String> path(Player player) {
        var api = Bukkit.getServicesManager().load(BurPathApi.class);
        return api == null ? Optional.empty() : api.profile(player).map(profile -> "burpath:" + profile.pathId());
    }
}
