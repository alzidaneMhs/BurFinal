package io.github.azenenen.burfinal.dungeon;

import io.github.azenenen.burfinal.config.Node;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

/**
 * A file in {@code dungeons/}: what happens when somebody enters a building that has a fight inside.
 *
 * @param marker  the role of the places that count as the entrance, or empty for the whole building
 * @param lockout milliseconds after a victory in which a player does not start it again, or 0
 */
public record DungeonDefinition(String id, String plainName, String structure, String encounter, String marker, double radius, Component title, Component subtitle,
                                Component message, Key sound, long lockout) {

    public static DungeonDefinition read(Node node) {
        var name = node.requiredText("name");
        var entry = node.child("entry");
        var dungeon = new DungeonDefinition(node.requiredId("id"), name, node.requiredId("structure"), node.requiredId("encounter"), entry.text("marker", ""),
                entry.number("radius", 6, 1, 64), entry.has("title") ? entry.message("title", "") : Component.text(name), entry.message("subtitle", ""),
                entry.message("message", ""), entry.has("sound") ? entry.sound("sound") : null, node.millis("lockout", 0));
        entry.reportUnknown();
        node.reportUnknown();
        return dungeon;
    }
}
