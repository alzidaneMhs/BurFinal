package io.github.azenenen.burfinal.integration;

import io.github.azenenen.akashic.api.AkashicApi;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

/** Asks Akashic. Only load this class if Akashic is installed. */
final class AkashicHook {

    private AkashicHook() {}

    static boolean ready() {
        return Bukkit.getServicesManager().load(AkashicApi.class) != null;
    }

    static Optional<NamespacedKey> weapon(ItemStack item) {
        var api = Bukkit.getServicesManager().load(AkashicApi.class);
        return api == null || item.isEmpty() ? Optional.empty() : api.weaponOn(item);
    }

    /** Akashic decides itself whether the weapon may exist a second time. */
    static Optional<ItemStack> create(NamespacedKey weapon) {
        var api = Bukkit.getServicesManager().load(AkashicApi.class);
        return api == null ? Optional.empty() : api.createWeapon(weapon);
    }
}
