package io.github.azenenen.burfinal.biome;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Span;
import io.github.azenenen.burfinal.structure.StructureDefinition;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/** A file in {@code terrains/}: what happens in a biome. How it looks is decided by the datapack. */
public record BiomeDefinition(String id, String name, String dimension, boolean signature, StructureDefinition.Discovery discovery, int experience,
                              List<Hazard> hazards, List<Roaming> roaming, WardenRule warden, List<String> structures) {

    /**
     * A boss that lives in the open.
     *
     * @param every         ticks between two tries while somebody is there
     * @param afterEntering ticks that a player has to stay first
     * @param cooldown      milliseconds after one has appeared in a world
     */
    public record Roaming(String boss, double chance, int every, int afterEntering, long cooldown, Span distance, int limit, When when) {}

    /** Keeps the number of wardens that spawn by themselves small. */
    public record WardenRule(int limit, double distance, long cooldown) {}

    public static BiomeDefinition read(Node node) {
        var id = node.requiredId("id");
        var name = node.requiredText("name");
        var signature = node.flag("signature", false);
        var title = Component.text(name, signature ? TextColor.color(0xE8B3FF) : NamedTextColor.WHITE);
        var discovery = StructureDefinition.Discovery.read(node.child("discovery"), title, Component.empty());
        var hazards = node.children("hazards").stream().map(Hazard::read).toList();
        var roaming = new ArrayList<Roaming>();
        for (var one : node.children("roaming-bosses")) {
            roaming.add(new Roaming(one.requiredId("boss"), one.number("chance", 0.1, 0, 1), Math.max(200, one.ticks("every", 6_000)),
                    one.ticks("after-entering", 1_200), one.millis("cooldown", 3_600_000), one.span("distance", new Span(24, 40), 96),
                    one.whole("limit", 1, 1, 10), When.read(one.child("when"))));
            one.reportUnknown();
        }
        WardenRule warden = null;
        if (node.has("warden")) {
            var rule = node.child("warden");
            warden = new WardenRule(rule.whole("limit-per-world", 3, 0, 50), rule.number("distance", 96, 0, 512), rule.millis("cooldown", 600_000));
            rule.reportUnknown();
        }
        var definition = new BiomeDefinition(id, name, node.text("dimension", "OVERWORLD"), signature, discovery,
                node.whole("first-visit-experience", 0, 0, 100_000), hazards, List.copyOf(roaming), warden, node.ids("structures"));
        node.reportUnknown();
        return definition;
    }
}
