package io.github.azenenen.burfinal.integration;

import io.github.azenenen.burenchant.api.BurEnchantApi;
import java.util.Optional;
import java.util.Set;
import java.util.random.RandomGenerator;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;

/** Asks BurEnchant. Only load this class if BurEnchant is installed. */
final class BurEnchantHook {

    private BurEnchantHook() {}

    static boolean ready() {
        return Bukkit.getServicesManager().load(BurEnchantApi.class) != null;
    }

    static Set<NamespacedKey> on(ItemStack item) {
        var api = Bukkit.getServicesManager().load(BurEnchantApi.class);
        return api == null || item.isEmpty() ? Set.of() : api.enchantmentsOn(item).keySet();
    }

    /**
     * A book with an enchantment that is switched on. All of them are equally likely.
     *
     * @param level  0 for any level that the enchantment has
     * @param rarity {@code null} for all rarities
     */
    static Optional<ItemStack> anyBook(int level, String rarity, RandomGenerator random) {
        var api = Bukkit.getServicesManager().load(BurEnchantApi.class);
        if (api == null) {
            return Optional.empty();
        }
        var possible = api.enchantments().stream().filter(one -> one.enabled() && (rarity == null || rarity.equalsIgnoreCase(one.rarity()))).toList();
        if (possible.isEmpty()) {
            return Optional.empty();
        }
        var chosen = possible.get(random.nextInt(possible.size()));
        return api.createBook(chosen.id(), level > 0 ? Math.min(level, chosen.maxLevel()) : random.nextInt(chosen.maxLevel()) + 1);
    }

    /** A book. BurEnchant decides itself whether the enchantment exists and whether it has this level. */
    static Optional<ItemStack> book(NamespacedKey enchantment, int level) {
        var api = Bukkit.getServicesManager().load(BurEnchantApi.class);
        return api == null ? Optional.empty() : api.createBook(enchantment, level);
    }
}
