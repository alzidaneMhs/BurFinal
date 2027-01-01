package io.github.azenenen.burfinal.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Problem;
import io.github.azenenen.burfinal.item.ItemEntry;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class LootTableTest {

    private static LootTable read(String entry, List<Problem> problems) throws InvalidConfigurationException {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("id: burfinal:test\nentries:\n  - {" + entry + "}\n");
        return LootTable.read(new Node(yaml, "test.yml", "", problems));
    }

    @Test
    void booksOfBurEnchant() throws InvalidConfigurationException {
        var problems = new ArrayList<Problem>();
        assertEquals(ItemEntry.Rarity.EPIC, read("item: burenchant:random, rarity: EPIC, weight: 3", problems).entries().getFirst().rarity());
        assertEquals(null, read("item: burenchant:random, enchant-level: 2", problems).entries().getFirst().rarity());
        read("item: burenchant:lifesteal, enchant-level: 2", problems);
        assertEquals(List.of(), problems);
    }

    @Test
    void aWrongRarityIsReported() throws InvalidConfigurationException {
        for (var wrong : List.of("item: burenchant:random, rarity: LEGENDARY", "item: burenchant:lifesteal, rarity: EPIC", "item: minecraft:book, rarity: EPIC")) {
            var problems = new ArrayList<Problem>();
            read(wrong, problems);
            assertEquals(1, problems.size(), wrong + " " + problems);
        }
    }
}
