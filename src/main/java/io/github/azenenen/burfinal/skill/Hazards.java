package io.github.azenenen.burfinal.skill;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

/** Dangerous places that a boss leaves behind for a while. They are visible before they do anything. */
public final class Hazards {

    /**
     * @param arm      ticks in which only the edge is shown
     * @param duration ticks in which it is dangerous
     * @param every    ticks between two times
     */
    public record Zone(double radius, int arm, int duration, int every, Particle particle, Color color, boolean followsBoss) {}

    private static final Vector ANYWHERE = new Vector(0, 0, 1);
    private static final double HEIGHT = 3;

    private static final class Active {
        private final SkillContext context;
        private final Location place;
        private final Zone zone;
        private final Shape shape;
        private final List<Action> actions;
        private int age;

        private Active(SkillContext context, Location place, Zone zone, List<Action> actions) {
            this.context = context;
            this.place = place;
            this.zone = zone;
            this.shape = new Shape(Shape.Kind.CIRCLE, zone.radius(), 0, 0, 0, HEIGHT);
            this.actions = actions;
        }
    }

    private final int most;
    private final List<Active> zones = new ArrayList<>();

    public Hazards(int most) {
        this.most = most;
    }

    void create(SkillContext context, Location place, Zone zone, List<Action> actions) {
        if (zones.size() < most) {
            zones.add(new Active(context, place.clone(), zone, actions));
        }
    }

    public int size() {
        return zones.size();
    }

    public void tick() {
        for (var active : List.copyOf(zones)) {
            if (active.age > active.zone.arm() + active.zone.duration() || !active.place.isChunkLoaded()) {
                zones.remove(active);
                continue;
            }
            if (active.zone.followsBoss() && active.context.boss().present()) {
                active.place.set(active.context.boss().location().getX(), active.context.boss().location().getY(), active.context.boss().location().getZ());
            }
            step(active);
            active.age++;
        }
    }

    private void step(Active active) {
        var zone = active.zone;
        var encounter = active.context.encounter();
        if (active.age % 5 == 0) {
            for (var point : active.shape.outline(ANYWHERE, 28)) {
                encounter.show(Particle.DUST, active.place.clone().add(point).add(0, 0.15, 0), 1, 0, 0, zone.color());
            }
            if (active.age >= zone.arm()) {
                for (var point : active.shape.filling(ANYWHERE, 14)) {
                    encounter.show(zone.particle(), active.place.clone().add(point).add(0, 0.2, 0), 1, 0.3, 0.01, zone.color());
                }
            }
        }
        if (active.age >= zone.arm() && (active.age - zone.arm()) % zone.every() == 0) {
            var inside = encounter.fighters().stream().filter(fighter -> active.shape.contains(
                    fighter.getLocation().toVector().subtract(active.place.toVector()), ANYWHERE)).map(LivingEntity.class::cast).toList();
            if (!inside.isEmpty()) {
                Action.run(active.actions, active.context.at(active.place.clone(), () -> inside));
            }
        }
    }

    public void clear() {
        zones.clear();
    }
}
