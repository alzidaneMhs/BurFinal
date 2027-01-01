package io.github.azenenen.burfinal.item;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Span;
import java.util.Optional;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * An item in a loot or reward table.
 *
 * @param weight  how often it is chosen compared to the others
 * @param enchant level at which it is enchanted as at an enchanting table, or 0. For a book of BurEnchant, the level of the enchantment
 * @param rarity  which books {@link #RANDOM_BOOK} can be, or {@code null} for all of them
 */
public record ItemEntry(String item, int weight, Span amount, int enchant, Rarity rarity) {

    /** Any enchantment that BurEnchant has at that moment. So new ones are found without changing a file here. */
    public static final String RANDOM_BOOK = "burenchant:random";

    /** The rarities of BurEnchant. */
    public enum Rarity { COMMON, RARE, EPIC, SAINT, SUPREME }

    public static ItemEntry read(Node node) {
        var id = node.requiredId("item");
        var rarity = node.option("rarity", Rarity.class, null);
        if (rarity != null && !id.equals(RANDOM_BOOK)) {
            node.problem("rarity", "only works together with 'item: " + RANDOM_BOOK + "'");
        }
        return new ItemEntry(id.startsWith(Node.NAMESPACE) && !node.text("item", "").contains(":") ? "minecraft:" + node.text("item", "") : id,
                node.whole("weight", 1, 0, 1_000_000), node.span("amount", Span.ONE, 6_400), node.whole("enchant-level", 0, 0, 60), rarity);
    }

    public Optional<ItemStack> create(Items items, RandomGenerator random, Function<String, Optional<ItemStack>> weapons) {
        if (item.equals(RANDOM_BOOK)) {
            return weapons.apply(item + "/" + enchant + (rarity == null ? "" : "/" + rarity));
        }
        if (item.startsWith("burenchant:")) {
            // A book of BurEnchant. Its level is what enchant-level says.
            return weapons.apply(item + "/" + Math.max(1, enchant));
        }
        return items.create(item, Math.max(1, amount.whole(random)), weapons).map(created -> {
            if (enchant == 0) {
                return created;
            }
            // Books become enchanted books, as in chests of Minecraft.
            var start = created.getType() == Material.BOOK ? ItemStack.of(Material.BOOK) : created;
            return start.enchantWithLevels(enchant, true, new java.util.Random(random.nextLong()));
        });
    }
}
