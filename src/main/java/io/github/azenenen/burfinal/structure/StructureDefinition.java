package io.github.azenenen.burfinal.structure;

import io.github.azenenen.burfinal.config.Node;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

/** A file in {@code structures/}: what the owner of the server can change about a structure. */
public record StructureDefinition(String id, Component name, String plainName, Tier tier, String lootProfile, Discovery discovery) {

    /**
     * What happens when somebody finds a structure.
     *
     * @param repeatAfter milliseconds after which the message can appear again, or 0 for never
     */
    public record Discovery(boolean enabled, long repeatAfter, Component title, Component subtitle, Key sound, boolean announce) {

        public static Discovery read(Node node, Component title, Component subtitle) {
            var enabled = node.flag("enabled", true);
            var once = node.flag("first-visit-only", true);
            var repeat = node.millis("repeat-after", 24 * 3_600_000L);
            var shown = new Discovery(enabled, once ? 0 : repeat,
                    node.has("title") ? node.message("title", "") : title,
                    node.has("subtitle") ? node.message("subtitle", "") : subtitle,
                    node.has("sound") ? node.sound("sound") : null, node.flag("announce-to-server", false));
            node.reportUnknown();
            return shown;
        }
    }

    public static StructureDefinition read(Node node, Blueprint blueprint) {
        var id = node.requiredId("id");
        var plain = node.requiredText("name");
        var tier = node.option("rarity", Tier.class, blueprint == null ? Tier.COMMON : blueprint.tier());
        node.text("dimension", "");
        var placement = node.child("placement");
        // The bootstrap reads these before the server starts. Here they are only checked.
        placement.flag("enabled", true);
        placement.whole("weight", 100, 0, 100_000);
        placement.ids("biomes");
        placement.reportUnknown();
        var name = Component.text(plain, tier.color());
        var discovery = Discovery.read(node.child("discovery"), name, Component.empty());
        var profile = node.id("loot-profile");
        node.reportUnknown();
        return new StructureDefinition(id, name, plain, tier, profile, discovery);
    }
}
