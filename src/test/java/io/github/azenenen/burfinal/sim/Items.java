package io.github.azenenen.burfinal.sim;

import io.papermc.paper.registry.set.RegistryKeySet;
import java.util.Random;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.mockbukkit.mockbukkit.inventory.ItemFactoryMock;

/** Enchants everything with Unbreaking. */
public class Items extends ItemFactoryMock {

    @Override
    public ItemStack enchantWithLevels(ItemStack item, int levels, boolean treasure, Random random) {
        var enchanted = item.clone();
        enchanted.addUnsafeEnchantment(Enchantment.UNBREAKING, 1 + levels / 15);
        return enchanted;
    }

    @Override
    public ItemStack enchantWithLevels(ItemStack item, int levels, RegistryKeySet<Enchantment> from, Random random) {
        return enchantWithLevels(item, levels, false, random);
    }
}
