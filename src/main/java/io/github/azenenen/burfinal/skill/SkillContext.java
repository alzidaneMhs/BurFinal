package io.github.azenenen.burfinal.skill;

import io.github.azenenen.burfinal.boss.Boss;
import io.github.azenenen.burfinal.encounter.Encounter;
import java.util.List;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

/**
 * What the actions of a skill work with.
 *
 * @param skill     the ID of the skill, or of the phase whose actions these are
 * @param shape     the area of the skill
 * @param center    the middle of the area. Never change it, make a copy
 * @param direction where the area looks to, without a height and with the length 1
 * @param targets   who is hit right now
 */
public record SkillContext(Boss boss, String skill, Shape shape, Location center, Vector direction, Supplier<List<LivingEntity>> targets) {

    public Encounter encounter() {
        return boss.encounter();
    }

    /** The same skill, but at another place and for somebody else. Used by projectiles and hazards. */
    public SkillContext at(Location place, Supplier<List<LivingEntity>> hit) {
        return new SkillContext(boss, skill, shape, place, direction, hit);
    }

    /** Who receives an action. */
    List<LivingEntity> receivers(Action.Receiver receiver) {
        return switch (receiver) {
            case TARGETS -> targets.get();
            case BOSS -> List.of(boss.entity());
            case PARTICIPANTS -> List.copyOf(encounter().fighters());
            case ADDS -> encounter().adds();
        };
    }
}
