package io.github.azenenen.burfinal.reward;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Span;
import io.github.azenenen.burfinal.item.ItemEntry;
import java.util.List;

/**
 * What a boss gives.
 *
 * @param guaranteed every player gets all of these, as far as their chance and requirements allow
 * @param rolls      how often something is chosen from {@code bonus}, by weight
 * @param first      only for the first victory of a player
 * @param repeat     only for later ones
 * @param cooldown   milliseconds until a player can get this table again, or 0
 */
public record RewardTable(String id, List<Entry> guaranteed, Span rolls, List<Entry> bonus, List<Entry> first, List<Entry> repeat, long cooldown) {

    public enum Type { ITEM, EXPERIENCE, COMMAND }

    /**
     * @param command      the name of a command from {@code rewards.commands} in config.yml. Never the command itself
     * @param share        the part of the whole contribution a player needs, from 0 to 1
     * @param perEncounter how many players can get it in one fight, or 0 for all
     */
    public record Entry(Type type, ItemEntry item, String command, Span amount, int weight, double chance, double share, int perEncounter) {

        static Entry read(Node node) {
            var type = node.has("experience") ? Type.EXPERIENCE : node.has("command") ? Type.COMMAND : Type.ITEM;
            var item = type == Type.ITEM ? ItemEntry.read(node) : null;
            var amount = type == Type.EXPERIENCE ? node.span("experience", Span.ONE, 1_000_000) : node.span("amount", Span.ONE, 6_400);
            var entry = new Entry(type, item, node.text("command", null), amount, node.whole("weight", 1, 0, 1_000_000), node.number("chance", 1, 0, 1),
                    node.number("minimum-share", 0, 0, 1), node.whole("per-encounter", 0, 0, 1_000));
            node.reportUnknown();
            return entry;
        }
    }

    public static RewardTable read(Node node) {
        var table = new RewardTable(node.requiredId("id"), entries(node, "guaranteed"), node.span("bonus-rolls", new Span(0, 0), 50), entries(node, "bonus"),
                entries(node, "first-clear"), entries(node, "repeat-clear"), node.millis("cooldown", 0));
        node.reportUnknown();
        return table;
    }

    private static List<Entry> entries(Node node, String key) {
        return node.children(key).stream().map(Entry::read).toList();
    }

    public List<Entry> all() {
        return java.util.stream.Stream.of(guaranteed, bonus, first, repeat).flatMap(List::stream).toList();
    }
}
