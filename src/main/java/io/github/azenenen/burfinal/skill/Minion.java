package io.github.azenenen.burfinal.skill;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.entity.Equipment;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;

/**
 * A creature that helps a boss or guards a place. A value of 0 leaves it as it is in Minecraft.
 *
 * @param lifetime ticks until it vanishes, or 0
 * @param most     how many of this fight can be alive at once
 */
public record Minion(EntityType type, Component name, double health, double damage, double speed, double scale, int lifetime, int most, boolean baby,
                     boolean glowing, Equipment equipment) {

    public static Minion read(Node node) {
        var type = node.find("entity", EntityType.ZOMBIE, Minion::type, "a creature that can fight");
        if (!node.has("entity")) {
            node.problem("entity", "is missing");
        }
        return new Minion(type, node.message("name", ""), node.number("health", 0, 0, 1_024), node.number("damage", 0, 0, 200), node.number("speed", 0, 0, 1),
                node.number("scale", 1, 0.2, 6), node.ticks("lifetime", 0), node.whole("most-alive", 8, 1, 40), node.flag("baby", false),
                node.flag("glowing", false), Equipment.read(node.child("equipment")));
    }

    /** Creatures that belong to the player or end the game are not for this. */
    public static EntityType type(String name) {
        var type = EntityType.fromName(name.replace("minecraft:", ""));
        if (type == null || type.getEntityClass() == null || !Mob.class.isAssignableFrom(type.getEntityClass()) || type == EntityType.ENDER_DRAGON) {
            return null;
        }
        return type;
    }
}
