package io.github.azenenen.burfinal.skill;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * The projectiles of one fight. They are calculated by the plugin instead of being entities of Minecraft, so they never break
 * blocks, never stay behind, and only hit those who take part.
 */
public final class Projectiles {

    /**
     * @param speed  blocks per tick
     * @param size   how close it has to come to hit
     * @param homing how strongly it turns to its target, from 0 to 1
     */
    public record Flight(double speed, double range, double size, double homing, double gravity, boolean pierce, boolean throughBlocks, Particle particle,
                         Color color, Material item) {}

    private static final class Shot {
        private final SkillContext context;
        private final Flight flight;
        private final List<Action> hits;
        private final LivingEntity target;
        private final Location place;
        private final Vector velocity;
        private final Set<UUID> struck = new HashSet<>();
        private final ItemDisplay display;
        private double flown;

        private Shot(SkillContext context, Location from, Vector direction, Flight flight, LivingEntity target, List<Action> hits, ItemDisplay display) {
            this.context = context;
            this.place = from;
            this.velocity = direction.multiply(flight.speed());
            this.flight = flight;
            this.target = target;
            this.hits = hits;
            this.display = display;
        }
    }

    private final int most;
    private final List<Shot> shots = new ArrayList<>();

    /** @param most how many can fly at once */
    public Projectiles(int most) {
        this.most = most;
    }

    void shoot(SkillContext context, Location from, Vector direction, Flight flight, LivingEntity target, List<Action> hits) {
        if (shots.size() >= most) {
            return;
        }
        ItemDisplay display = null;
        if (flight.item() != null) {
            display = from.getWorld().spawn(from, ItemDisplay.class, created -> {
                created.setPersistent(false);
                created.setItemStack(ItemStack.of(flight.item()));
                created.setTeleportDuration(1);
            });
            context.encounter().own(display);
        }
        shots.add(new Shot(context, from.clone(), direction.clone(), flight, target, hits, display));
    }

    public int size() {
        return shots.size();
    }

    public void tick() {
        // A hit can shoot new ones.
        for (var shot : List.copyOf(shots)) {
            if (!move(shot)) {
                remove(shot);
            }
        }
    }

    private void remove(Shot shot) {
        shots.remove(shot);
        if (shot.display != null) {
            shot.display.remove();
        }
    }

    private boolean move(Shot shot) {
        var flight = shot.flight;
        if (flight.homing() > 0 && shot.target != null && shot.target.isValid() && shot.target.getWorld().equals(shot.place.getWorld())) {
            var wanted = shot.target.getEyeLocation().subtract(0, 0.4, 0).toVector().subtract(shot.place.toVector());
            if (wanted.lengthSquared() > 0.01) {
                shot.velocity.multiply(1 - flight.homing()).add(wanted.normalize().multiply(flight.speed() * flight.homing()));
                shot.velocity.normalize().multiply(flight.speed());
            }
        }
        shot.velocity.setY(shot.velocity.getY() - flight.gravity());
        var length = shot.velocity.length();
        if (length < 1e-6 || !shot.place.isChunkLoaded()) {
            return false;
        }
        var wall = flight.throughBlocks() ? null
                : shot.place.getWorld().rayTraceBlocks(shot.place, shot.velocity.clone(), length, FluidCollisionMode.NEVER, true);
        var step = wall == null ? length : wall.getHitPosition().distance(shot.place.toVector());
        var direction = shot.velocity.clone().normalize();
        for (var fighter : shot.context.encounter().fighters()) {
            if (shot.struck.contains(fighter.getUniqueId()) || !fighter.getWorld().equals(shot.place.getWorld())) {
                continue;
            }
            var box = fighter.getBoundingBox().expand(flight.size());
            if (box.contains(shot.place.toVector()) || step > 0 && box.rayTrace(shot.place.toVector(), direction, step) != null) {
                shot.struck.add(fighter.getUniqueId());
                hit(shot, fighter.getLocation(), List.of(fighter));
                if (!flight.pierce()) {
                    return false;
                }
            }
        }
        shot.place.add(direction.multiply(step));
        shot.flown += step;
        shot.context.encounter().show(flight.particle(), shot.place, 2, 0.05, 0, flight.color());
        if (shot.display != null) {
            shot.display.teleport(shot.place);
        }
        if (wall != null) {
            // Slightly before the wall, or what happens there would be inside of it.
            hit(shot, shot.place.clone().subtract(shot.velocity.clone().normalize().multiply(0.3)), List.of());
            return false;
        }
        if (shot.flown >= flight.range()) {
            hit(shot, shot.place, List.of());
            return false;
        }
        return true;
    }

    private static void hit(Shot shot, Location place, List<LivingEntity> hit) {
        Action.run(shot.hits, shot.context.at(place.clone(), () -> hit.stream().filter(LivingEntity::isValid).toList()));
    }

    public void clear() {
        List.copyOf(shots).forEach(this::remove);
    }
}
