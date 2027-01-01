package io.github.azenenen.burfinal.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.azenenen.burfinal.Game;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Stray;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** An invisible creature still shows its armor and its weapon, unless those have no model. */
class EquipmentTest {

    @Test
    void hiddenEquipmentHasNoModel() throws Exception {
        try (var game = new Game()) {
            // MockBukkit forgets the model as soon as an item gets its settings, so they are looked at before that.
            for (var worn : Map.of(EquipmentSlot.HEAD, Material.SMITHING_TABLE, EquipmentSlot.CHEST, Material.NETHERITE_CHESTPLATE, EquipmentSlot.FEET, Material.LEATHER_BOOTS).entrySet()) {
                var meta = ItemStack.of(worn.getValue()).getItemMeta();
                Equipment.hide(meta, worn.getKey());
                assertEquals(NamespacedKey.minecraft("air"), meta.getItemModel());
                assertEquals(worn.getKey(), meta.getEquippable().getSlot());
                assertNull(meta.getEquippable().getModel());
            }
            var bow = ItemStack.of(Material.BOW).getItemMeta();
            Equipment.hide(bow, EquipmentSlot.HAND);
            assertEquals(NamespacedKey.minecraft("air"), bow.getItemModel());
            assertFalse(bow.hasEquippable(), "it must stay in the hand");

            // The game draws heads by itself, so there must not be any.
            var mob = game.world.spawn(game.ground(0, 0), Stray.class);
            var equipment = new Equipment(new EnumMap<>(Map.of(EquipmentSlot.HEAD, ItemStack.of(Material.DRAGON_HEAD), EquipmentSlot.HAND, ItemStack.of(Material.BOW))));
            equipment.put(mob);
            assertEquals(Material.DRAGON_HEAD, mob.getEquipment().getHelmet().getType());
            equipment.put(mob, true);
            assertEquals(Material.BOW, mob.getEquipment().getItemInMainHand().getType());
            var helmet = mob.getEquipment().getHelmet();
            assertEquals(true, helmet == null || helmet.isEmpty());
        }
    }
}
