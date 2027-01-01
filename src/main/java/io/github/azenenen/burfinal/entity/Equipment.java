package io.github.azenenen.burfinal.entity;

import io.github.azenenen.burfinal.config.Node;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;

/** What a creature wears and holds. None of it is ever dropped. */
public record Equipment(Map<EquipmentSlot, ItemStack> items) {

    private static final Map<String, EquipmentSlot> SLOTS = Map.of("head", EquipmentSlot.HEAD, "chest", EquipmentSlot.CHEST, "legs", EquipmentSlot.LEGS,
            "feet", EquipmentSlot.FEET, "main-hand", EquipmentSlot.HAND, "off-hand", EquipmentSlot.OFF_HAND);

    /** An item is written as its name, for example {@code netherite_sword}, {@code netherite_sword*} with a glint, or {@code leather_boots#3a0ca3} with a color. */
    public static Equipment read(Node node) {
        var items = new EnumMap<EquipmentSlot, ItemStack>(EquipmentSlot.class);
        SLOTS.forEach((name, slot) -> {
            var item = node.find(name, null, Equipment::item, "an item of Minecraft");
            if (item != null) {
                items.put(slot, item);
            }
        });
        node.reportUnknown();
        return new Equipment(items);
    }

    private static ItemStack item(String text) {
        var glint = text.endsWith("*");
        var name = glint ? text.substring(0, text.length() - 1) : text;
        Color color = null;
        var hash = name.indexOf('#');
        if (hash > 0) {
            try {
                color = Color.fromRGB(Integer.parseInt(name.substring(hash + 1), 16));
            } catch (IllegalArgumentException exception) {
                return null;
            }
            name = name.substring(0, hash);
        }
        var material = Material.matchMaterial(name);
        if (material == null || !material.isItem() || material.isAir()) {
            return null;
        }
        var item = ItemStack.of(material);
        if (glint) {
            item.addUnsafeEnchantment(Enchantment.UNBREAKING, 1);
        }
        if (color != null) {
            var tint = color;
            item.editMeta(LeatherArmorMeta.class, meta -> meta.setColor(tint));
        }
        return item;
    }

    public void put(LivingEntity entity) {
        put(entity, false);
    }

    /** @param hidden whether it keeps its effect without being seen, because a model has its own armor and weapons */
    public void put(LivingEntity entity, boolean hidden) {
        var worn = entity.getEquipment();
        if (worn == null) {
            return;
        }
        items.forEach((slot, item) -> {
            if (entity.canUseEquipmentSlot(slot)) {
                worn.setItem(slot, hidden ? hidden(slot, item) : item.clone(), true);
                worn.setDropChance(slot, 0);
            }
        });
    }

    private static ItemStack hidden(EquipmentSlot slot, ItemStack item) {
        if (Tag.ITEMS_SKULLS.isTagged(item.getType())) {
            // Heads are always drawn, whatever model they have.
            return null;
        }
        var result = item.clone();
        result.editMeta(meta -> hide(meta, slot));
        return result;
    }

    static void hide(ItemMeta meta, EquipmentSlot slot) {
        meta.setItemModel(NamespacedKey.minecraft("air"));
        if (!slot.isHand()) {
            var worn = meta.getEquippable();
            worn.setSlot(slot);
            worn.setModel(null);
            meta.setEquippable(worn);
        }
    }
}
