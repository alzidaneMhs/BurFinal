package io.github.azenenen.burfinal.item;

import io.github.azenenen.burfinal.config.Node;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Creates items by their ID: those of Minecraft, of BurFinal, and those of other plugins through their API. */
public final class Items {

    private final Map<String, CustomItem> custom;

    private Items(Map<String, CustomItem> custom) {
        this.custom = custom;
    }

    public static Items read(Node node) {
        var custom = new LinkedHashMap<String, CustomItem>();
        for (var key : node.keys()) {
            custom.put(Node.full(key), CustomItem.read(Node.full(key), node.child(key)));
        }
        return new Items(custom);
    }

    public Map<String, CustomItem> custom() {
        return java.util.Collections.unmodifiableMap(custom);
    }

    /** Whether an ID can be used in a file. Whether another plugin really has its item is only known while it runs. */
    public boolean knows(String id) {
        if (id.startsWith("akashic:") || id.startsWith("burenchant:")) {
            return true;
        }
        var material = id.startsWith("minecraft:") ? Material.matchMaterial(id) : null;
        return custom.containsKey(id) || material != null && material.isItem() && !material.isAir();
    }

    /** @param weapons creates an item of another plugin by its ID */
    public Optional<ItemStack> create(String id, int amount, Function<String, Optional<ItemStack>> weapons) {
        var item = custom.get(id);
        if (item != null) {
            return Optional.of(item.create(amount));
        }
        if (id.startsWith("akashic:")) {
            return weapons.apply(id);
        }
        var material = Material.matchMaterial(id);
        return material == null || !material.isItem() ? Optional.empty() : Optional.of(ItemStack.of(material, amount));
    }

    /** What an item is called, in the language of whoever reads it. */
    public Component name(String id) {
        var item = custom.get(id);
        if (item != null) {
            return item.name();
        }
        var material = Material.matchMaterial(id);
        return material == null ? Component.text(id) : Component.translatable(material);
    }

    /** The ID of an item of BurFinal. */
    public static Optional<String> idOf(ItemStack item) {
        return item == null || item.isEmpty() ? Optional.empty()
                : Optional.ofNullable(item.getPersistentDataContainer().get(CustomItem.KEY, PersistentDataType.STRING));
    }
}
