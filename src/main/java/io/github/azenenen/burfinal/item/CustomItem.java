package io.github.azenenen.burfinal.item;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.structure.Tier;
import io.github.azenenen.burfinal.util.Text;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** An item of BurFinal, defined in {@code items.yml}. */
public record CustomItem(String id, Material material, Component name, List<Component> lore, boolean glint, NamespacedKey model, int stack) {

    /** Stored on every such item, so that a renamed ordinary item is never mistaken for one. */
    static final NamespacedKey KEY = new NamespacedKey(Node.NAMESPACE, "item");

    static CustomItem read(String id, Node node) {
        var tier = node.option("rarity", Tier.class, Tier.RARE);
        var lore = new ArrayList<Component>();
        for (var line : Text.wrap(node.text("description", ""), 38)) {
            lore.add(Text.upright(Component.text(line, NamedTextColor.GRAY)));
        }
        var model = node.id("item-model");
        var item = new CustomItem(id, node.material("material", Material.PAPER), Text.upright(Component.text(node.requiredText("name"), tier.color())),
                List.copyOf(lore), node.flag("glint", true), model == null ? null : NamespacedKey.fromString(model), node.whole("max-stack", 16, 1, 99));
        if (!item.material().isItem()) {
            node.problem("material", "is a block that cannot be held");
        }
        node.reportUnknown();
        return item;
    }

    public ItemStack create(int amount) {
        var item = ItemStack.of(material, amount);
        item.editMeta(meta -> {
            meta.itemName(name);
            meta.lore(lore);
            meta.setMaxStackSize(stack);
            if (glint) {
                meta.setEnchantmentGlintOverride(true);
            }
            if (model != null) {
                meta.setItemModel(model);
            }
            meta.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, id);
        });
        return item;
    }
}
