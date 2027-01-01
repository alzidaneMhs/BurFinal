package io.github.azenenen.burfinal.loot;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.item.ItemEntry;
import java.util.List;

/** Things that can be in a chest. */
public record LootTable(String id, List<ItemEntry> entries) {

    public static LootTable read(Node node) {
        var entries = node.children("entries").stream().map(entry -> {
            var item = ItemEntry.read(entry);
            entry.reportUnknown();
            return item;
        }).toList();
        if (entries.isEmpty()) {
            node.problem("entries", "is missing");
        }
        var table = new LootTable(node.requiredId("id"), entries);
        node.reportUnknown();
        return table;
    }
}
