package io.github.azenenen.burfinal.skill;

import io.github.azenenen.burfinal.boss.Boss;
import io.github.azenenen.burfinal.spawn.SafeSpot;
import java.util.List;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** A skill that a boss is using, from the warning to the first action. */
public final class Cast {

    private static final int EVERY = 4;

    private final Boss boss;
    private final SkillDefinition skill;
    private final List<LivingEntity> chosen;
    private final int length;
    private Location center;
    private Vector direction;
    private int age;
    private double damage;

    /** @param target whom the boss looks at. May be {@code null} if the skill does not need anybody */
    public Cast(Boss boss, SkillDefinition skill, Player target, List<LivingEntity> chosen) {
        this.boss = boss;
        this.skill = skill;
        this.chosen = chosen;
        this.length = skill.cast();
        aim(target);
    }

    private void aim(Player target) {
        var from = boss.location();
        var to = target == null ? null : target.getLocation();
        direction = Action.flat(to == null || !to.getWorld().equals(from.getWorld()) ? from.getDirection() : to.toVector().subtract(from.toVector()));
        center = switch (skill.targeting()) {
            case AREA_AT_TARGET -> to == null ? from : SafeSpot.ground(to, 8);
            case FIXED_LOCATION -> boss.home().clone();
            case SELF, AREA_AROUND_BOSS, ENCOUNTER_PARTICIPANTS -> from;
            default -> to == null ? from : to;
        };
        var offset = skill.offset();
        if (skill.targeting() == Targeting.FIXED_LOCATION) {
            center.add(offset[0], offset[1], offset[2]);
        } else {
            // Forward, up and to the right.
            center.add(direction.getX() * offset[0] - direction.getZ() * offset[2], offset[1], direction.getZ() * offset[0] + direction.getX() * offset[2]);
        }
    }

    public SkillDefinition skill() {
        return skill;
    }

    public void start() {
        var telegraph = skill.telegraph();
        var encounter = boss.encounter();
        if (telegraph.sound() != null) {
            encounter.play(Sound.sound(telegraph.sound(), Sound.Source.HOSTILE, telegraph.volume(), telegraph.pitch()), boss.location());
        }
        for (var player : encounter.audience()) {
            if (!telegraph.title().equals(Component.empty())) {
                player.showTitle(Title.title(Component.empty(), telegraph.title(), Title.Times.times(java.time.Duration.ZERO, java.time.Duration.ofMillis(length * 50L + 300),
                        java.time.Duration.ofMillis(300))));
            }
            if (!telegraph.actionBar().equals(Component.empty())) {
                player.sendActionBar(telegraph.actionBar());
            }
        }
        boss.animate("cast");
    }

    /** @return whether the warning is over and the skill has begun */
    public boolean tick() {
        if (skill.tracks() && age < length * 3 / 4) {
            // The last quarter stands still, so that there is always time to leave.
            var target = chosen.isEmpty() ? boss.target() : chosen.getFirst() instanceof Player player ? player : boss.target();
            if (target != null) {
                aim(target);
            }
        }
        if (age % EVERY == 0 && skill.targeting().area()) {
            draw();
        }
        if (age++ < length) {
            return false;
        }
        Action.run(skill.actions(), context());
        return true;
    }

    private void draw() {
        var telegraph = skill.telegraph();
        var points = telegraph.outline() ? skill.shape().outline(direction, 64) : List.<Vector>of();
        for (var point : points) {
            boss.encounter().show(telegraph.particle(), center.clone().add(point).add(0, 0.2, 0), 1, 0, 0, telegraph.color());
        }
        if (telegraph.fill()) {
            // More and more of it, so that the time that is left can be seen.
            var all = skill.shape().filling(direction, 60);
            var shown = length == 0 ? all.size() : all.size() * Math.min(age, length) / length;
            for (var point : all.subList(0, shown)) {
                boss.encounter().show(telegraph.particle(), center.clone().add(point).add(0, 0.15, 0), 1, 0, 0, telegraph.color());
            }
        }
    }

    private SkillContext context() {
        var place = center.clone();
        var way = direction.clone();
        var shape = skill.shape();
        return new SkillContext(boss, skill.id(), shape, place, way, () -> switch (skill.targeting()) {
            case SELF -> List.of(boss.entity());
            case ENCOUNTER_PARTICIPANTS -> List.copyOf(boss.encounter().fighters());
            case AREA_AROUND_BOSS, AREA_AT_TARGET, FIXED_LOCATION -> boss.encounter().fighters().stream()
                    .filter(fighter -> shape.contains(fighter.getLocation().toVector().subtract(place.toVector()), way)).map(LivingEntity.class::cast).toList();
            default -> chosen.stream().filter(target -> boss.encounter().fights(target)).toList();
        });
    }

    /** @return whether the damage was enough to stop the skill */
    public boolean hurt(double amount) {
        damage += amount;
        return skill.interrupt() > 0 && damage >= skill.interrupt() * boss.healthFactor();
    }

    public void cancel() {
        Action.run(skill.cancelled(), context());
    }
}
