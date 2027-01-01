package io.github.azenenen.burfinal.entity;

import io.github.azenenen.burfinal.ai.AiProfile;
import io.github.azenenen.burfinal.combat.CombatMode;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.skill.Minion;
import java.util.EnumSet;
import java.util.Set;
import org.bukkit.entity.EntityType;

/**
 * Which creature of Minecraft a boss is, and how it looks.
 *
 * @param scale  compared to its normal size
 * @param width  the room that it needs, for finding a place
 * @param size   of slimes, magma cubes and phantoms
 * @param burning flames around it that do not hurt it
 */
public record EntityOptions(EntityType type, double scale, double width, double height, boolean baby, boolean glowing, boolean silent, boolean nameShown,
                            int size, boolean burning, Equipment equipment) {

    /** These are controlled by something that a plugin cannot replace on the ground. */
    private static final Set<EntityType> OWN_WILL = EnumSet.of(EntityType.WARDEN, EntityType.PIGLIN, EntityType.PIGLIN_BRUTE, EntityType.HOGLIN, EntityType.ZOGLIN,
            EntityType.BREEZE, EntityType.CREAKING, EntityType.GOAT, EntityType.CAMEL, EntityType.SNIFFER, EntityType.ARMADILLO, EntityType.FROG, EntityType.AXOLOTL,
            EntityType.ALLAY, EntityType.VILLAGER, EntityType.SLIME, EntityType.MAGMA_CUBE, EntityType.PHANTOM, EntityType.GHAST, EntityType.GUARDIAN,
            EntityType.ELDER_GUARDIAN, EntityType.SHULKER, EntityType.VEX);

    public static EntityOptions read(Node node) {
        node.requiredText("type");
        var type = node.find("type", EntityType.ZOMBIE, Minion::type, "a creature that can fight");
        var scale = node.number("scale", 1, 0.1, 12);
        node.flag("persistent", false);
        var options = new EntityOptions(type, scale, node.number("width", 0.9 * scale, 0.1, 32), node.number("height", 2 * scale, 0.1, 48), node.flag("baby", false),
                node.flag("glowing", false), node.flag("silent", false), node.flag("custom-name-visible", true), node.whole("size", 4, 1, 20),
                node.flag("on-fire", false), Equipment.read(node.child("equipment")));
        node.reportUnknown();
        return options;
    }

    /** What is wrong about a combination, or {@code null}. */
    public String unsupported(CombatMode mode, AiProfile.Movement movement) {
        if (mode != CombatMode.VANILLA_ENHANCED && movement == AiProfile.Movement.GROUND && OWN_WILL.contains(type)) {
            return type.key().value() + " cannot be moved by BurFinal on the ground. Use combat.mode VANILLA_ENHANCED, or ai.movement FLYING or STATIONARY";
        }
        if (mode == CombatMode.VANILLA_ENHANCED && movement != AiProfile.Movement.GROUND) {
            return "with combat.mode VANILLA_ENHANCED Minecraft moves the creature, so ai.movement must be GROUND";
        }
        return null;
    }
}
