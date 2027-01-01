package io.github.azenenen.burfinal.skill;

import io.github.azenenen.burfinal.combat.Damage;
import io.github.azenenen.burfinal.combat.DamageTag;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Span;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionEffectTypeCategory;
import org.bukkit.util.Vector;

/**
 * One step of a skill. What it does is put together while the file is read, so nothing has to be looked up during a fight. There
 * is no action that runs commands or code.
 *
 * @param delay  ticks after the cast
 * @param times  how often it happens
 * @param every  ticks between two times
 * @param inner  actions that this one starts later, for example when a projectile hits
 * @param boss   the boss that it summons, or {@code null}
 */
public record Action(Type type, int delay, int times, int every, double chance, Effect effect, List<Action> inner, String boss) {

    public enum Type {
        DAMAGE, HEAL, APPLY_POTION_EFFECT, REMOVE_POTION_EFFECT, KNOCKBACK, TELEPORT, PROJECTILE, EXPLOSION, SUMMON_ENTITY, PLAY_SOUND, PARTICLE,
        MESSAGE, TITLE, ACTION_BAR, CREATE_TEMPORARY_HAZARD, SET_BLOCK_WITH_REVERT, MODIFY_BOSS_ATTRIBUTE, ADD_THREAT, REMOVE_THREAT,
        LEAP, SHIELD, LIGHTNING, ANIMATION, ENCOUNTER_EVENT
    }

    public enum Receiver { TARGETS, BOSS, PARTICIPANTS, ADDS }

    /** Where an effect without a receiver happens. */
    private enum Place { CENTER, AREA, OUTLINE, TARGETS, BOSS, RANDOM }

    private enum Destination { TARGET, BEHIND_TARGET, CENTER, HOME, RANDOM, BOSS }

    @FunctionalInterface
    public interface Effect {
        void run(SkillContext context);
    }

    static List<Action> readAll(Node node, String key) {
        return node.children(key).stream().map(Action::read).toList();
    }

    /** Reads actions that do not belong to a skill, such as those of a phase. */
    public static List<Action> list(Node node, String key) {
        return readAll(node, key);
    }

    private static Action read(Node node) {
        var type = node.requiredOption("type", Type.class);
        var inner = new ArrayList<Action>();
        var boss = type == Type.SUMMON_ENTITY ? node.id("boss") : null;
        var effect = switch (type) {
            case DAMAGE -> damage(node);
            case HEAL -> heal(node);
            case APPLY_POTION_EFFECT -> apply(node);
            case REMOVE_POTION_EFFECT -> remove(node);
            case KNOCKBACK -> knockback(node);
            case TELEPORT -> teleport(node);
            case PROJECTILE -> projectile(node, inner);
            case EXPLOSION -> explosion(node);
            case SUMMON_ENTITY -> summon(node, boss);
            case PLAY_SOUND -> sound(node);
            case PARTICLE -> particle(node);
            case MESSAGE, TITLE, ACTION_BAR -> message(node, type);
            case CREATE_TEMPORARY_HAZARD -> hazard(node, inner);
            case SET_BLOCK_WITH_REVERT -> blocks(node);
            case MODIFY_BOSS_ATTRIBUTE -> attribute(node);
            case ADD_THREAT, REMOVE_THREAT -> threat(node, type == Type.ADD_THREAT ? 1 : -1);
            case LEAP -> leap(node);
            case SHIELD -> shield(node, inner);
            case LIGHTNING -> lightning(node);
            case ANIMATION -> animation(node);
            case ENCOUNTER_EVENT -> event(node);
        };
        var action = new Action(type, node.ticks("delay", 0), node.whole("times", 1, 1, 100), Math.max(1, node.ticks("every", 10)), node.number("chance", 1, 0, 1),
                effect, List.copyOf(inner), boss);
        node.reportUnknown();
        return action;
    }

    /** Runs actions one after another, at their times. They end when the boss is gone. */
    public static void run(List<Action> actions, SkillContext context) {
        for (var action : actions) {
            for (int time = 0; time < action.times(); time++) {
                context.boss().later(action.delay() + time * action.every(), () -> {
                    if (action.chance() >= 1 || ThreadLocalRandom.current().nextDouble() < action.chance()) {
                        action.effect().run(context);
                    }
                });
            }
        }
    }

    /** Ticks until the last action has begun. */
    public static int length(List<Action> actions) {
        return actions.stream().mapToInt(action -> action.delay() + (action.times() - 1) * action.every()).max().orElse(0);
    }

    private static Set<DamageTag> tags(Node node, DamageTag fallback) {
        var tags = EnumSet.noneOf(DamageTag.class);
        tags.addAll(node.each("kind", name -> {
            try {
                return DamageTag.valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                return null;
            }
        }, "one of " + Set.of(DamageTag.values())));
        if (tags.isEmpty()) {
            tags.add(fallback);
        }
        return tags;
    }

    private static Effect damage(Node node) {
        var amount = node.requiredNumber("amount", 0, 10_000);
        var percent = node.number("percent-of-health", 0, 0, 90) / 100;
        var ignore = node.flag("ignore-armor", false);
        var edge = node.number("at-edge", 1, 0, 1);
        var fire = node.ticks("fire", 0);
        var freeze = node.ticks("freeze", 0);
        var tags = tags(node, DamageTag.MELEE);
        var receiver = node.option("on", Receiver.class, Receiver.TARGETS);
        return context -> {
            for (var target : context.receivers(receiver)) {
                var reach = Math.max(1, context.shape().radius());
                var away = Math.min(1, horizontal(context.center(), target.getLocation()) / reach);
                var health = target instanceof Player player ? player.getAttribute(Attribute.MAX_HEALTH).getValue() * percent : 0;
                var damage = context.boss().damage(context.skill(), tags, amount + health).times(Damage.Stage.SKILL, 1 - (1 - edge) * away);
                if (context.encounter().hurt(context.boss(), target, damage, ignore)) {
                    if (fire > 0) {
                        target.setFireTicks(Math.max(target.getFireTicks(), fire));
                    }
                    if (freeze > 0) {
                        target.setFreezeTicks(Math.max(target.getFreezeTicks(), freeze));
                    }
                }
            }
        };
    }

    private static double horizontal(Location from, Location to) {
        return Math.hypot(from.getX() - to.getX(), from.getZ() - to.getZ());
    }

    private static Effect heal(Node node) {
        var amount = node.number("amount", 0, 0, 1_000_000);
        var percent = node.number("percent", 0, 0, 100) / 100;
        var receiver = node.option("on", Receiver.class, Receiver.BOSS);
        if (amount == 0 && percent == 0) {
            node.problem("amount", "is missing. Give an amount or a percent");
        }
        return context -> {
            for (var target : context.receivers(receiver)) {
                var boss = context.encounter().bossOf(target);
                if (boss != null) {
                    boss.heal(amount + percent * boss.maxHealth());
                } else {
                    var most = target.getAttribute(Attribute.MAX_HEALTH).getValue();
                    target.setHealth(Math.min(most, target.getHealth() + amount + percent * most));
                }
            }
        };
    }

    private static Effect apply(Node node) {
        if (!node.has("effect")) {
            node.problem("effect", "is missing");
        }
        var effect = new PotionEffect(node.registered("effect", RegistryKey.MOB_EFFECT, PotionEffectType.SLOWNESS), node.ticks("duration", 100),
                node.whole("level", 1, 1, 20) - 1, false, true, true);
        var receiver = node.option("on", Receiver.class, Receiver.TARGETS);
        return context -> context.receivers(receiver).forEach(target -> target.addPotionEffect(effect));
    }

    private static Effect remove(Node node) {
        var effect = node.registered("effect", RegistryKey.MOB_EFFECT, null);
        var receiver = node.option("on", Receiver.class, Receiver.TARGETS);
        return context -> {
            for (var target : context.receivers(receiver)) {
                if (effect != null) {
                    target.removePotionEffect(effect);
                } else {
                    target.getActivePotionEffects().stream().map(PotionEffect::getType)
                            .filter(type -> type.getCategory() == PotionEffectTypeCategory.BENEFICIAL).forEach(target::removePotionEffect);
                }
            }
        };
    }

    private static Effect knockback(Node node) {
        var strength = node.number("strength", 1, 0, 6);
        var lift = node.number("lift", 0.35, 0, 3);
        var pull = node.flag("pull", false);
        return context -> {
            for (var target : context.targets().get()) {
                var away = target.getLocation().toVector().subtract(context.center().toVector()).setY(0);
                if (away.lengthSquared() < 0.01) {
                    away = context.direction().clone();
                }
                var resistance = target.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
                var left = 1 - (resistance == null ? 0 : Math.clamp(resistance.getValue(), 0, 1));
                if (pull) {
                    // Not more than what brings somebody to the middle.
                    away.multiply(-1).normalize().multiply(Math.min(strength, away.length() * 0.3));
                } else {
                    away.normalize().multiply(strength);
                }
                target.setVelocity(target.getVelocity().multiply(0.3).add(away.multiply(left)).setY(lift * left));
            }
        };
    }

    private static Effect teleport(Node node) {
        var destination = node.option("to", Destination.class, Destination.BEHIND_TARGET);
        var distance = node.number("distance", 3, 0, 48);
        var receiver = node.option("on", Receiver.class, Receiver.BOSS);
        return context -> {
            var boss = context.boss();
            for (var moved : context.receivers(receiver)) {
                var target = boss.target();
                Location to = switch (destination) {
                    case CENTER -> context.center().clone();
                    case HOME -> boss.home().clone();
                    case BOSS -> boss.location().add(boss.location().getDirection().setY(0).multiply(distance));
                    case RANDOM -> {
                        var angle = ThreadLocalRandom.current().nextDouble(Math.TAU);
                        yield boss.home().clone().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
                    }
                    case TARGET, BEHIND_TARGET -> {
                        if (target == null) {
                            yield null;
                        }
                        var look = target.getLocation().getDirection().setY(0);
                        look = look.lengthSquared() < 0.01 ? context.direction().clone() : look.normalize();
                        yield target.getLocation().subtract(look.multiply(destination == Destination.TARGET ? -distance : distance));
                    }
                };
                if (to != null) {
                    context.encounter().move(moved, to);
                }
            }
        };
    }

    private static Effect projectile(Node node, List<Action> inner) {
        inner.addAll(readAll(node, "on-hit"));
        if (inner.isEmpty()) {
            node.problem("on-hit", "is missing. A projectile does nothing by itself");
        }
        var look = node.particle("particle", Particle.FLAME);
        var color = node.find("color", Color.fromRGB(0xFFFFFF), Telegraph::color, "a color such as #FF3B30");
        var item = node.material("item", null);
        if (!Telegraph.plain(look)) {
            node.problem("particle", "needs more data than can be given here");
        }
        var flight = new Projectiles.Flight(node.number("speed", 0.8, 0.05, 4), node.number("range", 32, 1, 128), node.number("size", 0.8, 0.1, 6),
                node.number("homing", 0, 0, 1), node.number("gravity", 0, 0, 0.2), node.flag("pierce", false), node.flag("through-blocks", false), look, color, item);
        var count = node.whole("count", 1, 1, 48);
        var spread = node.number("spread", 0, 0, 360);
        var fan = node.flag("fan", true);
        var hits = List.copyOf(inner);
        return context -> {
            var boss = context.boss();
            var from = boss.eye();
            var aims = context.targets().get();
            for (int i = 0; i < count; i++) {
                var to = aims.isEmpty() ? context.center().clone().add(0, 1, 0) : aims.get(i % aims.size()).getEyeLocation().subtract(0, 0.4, 0);
                var direction = to.toVector().subtract(from.toVector());
                if (direction.lengthSquared() < 0.01) {
                    direction = context.direction().clone();
                }
                var random = ThreadLocalRandom.current();
                var turn = spread == 0 ? 0 : fan && count > 1 ? spread * ((double) i / (spread >= 360 ? count : count - 1) - 0.5) : random.nextDouble(-spread / 2, spread / 2);
                direction.normalize().rotateAroundY(Math.toRadians(turn));
                context.encounter().projectiles().shoot(context, from, direction, flight, aims.isEmpty() ? null : aims.get(i % aims.size()), hits);
            }
        };
    }

    private static Effect explosion(Node node) {
        var radius = node.number("radius", 4, 0.5, 32);
        var amount = node.requiredNumber("amount", 0, 10_000);
        var edge = node.number("at-edge", 0.3, 0, 1);
        var push = node.number("knockback", 0.8, 0, 5);
        var tags = tags(node, DamageTag.EXPLOSION);
        return context -> {
            var center = context.center();
            context.encounter().show(Particle.EXPLOSION_EMITTER, center.clone().add(0, 1, 0), 1, 0, 0, null);
            context.encounter().play(Sound.sound(org.bukkit.Sound.ENTITY_GENERIC_EXPLODE, Sound.Source.HOSTILE, 1.4f, 0.8f), center);
            // Never a real explosion: it would break blocks and hurt people who have nothing to do with this.
            for (var target : context.encounter().fighters()) {
                var distance = target.getLocation().distance(center);
                if (distance > radius) {
                    continue;
                }
                var damage = context.boss().damage(context.skill(), tags, amount).times(Damage.Stage.SKILL, 1 - (1 - edge) * distance / radius);
                context.encounter().hurt(context.boss(), target, damage, false);
                var away = target.getLocation().toVector().subtract(center.toVector()).setY(0);
                if (away.lengthSquared() > 0.01) {
                    target.setVelocity(away.normalize().multiply(push * (1 - distance / radius * 0.6)).setY(0.4));
                }
            }
        };
    }

    private static Effect summon(Node node, String boss) {
        var amount = node.span("count", Span.ONE, 24);
        var radius = node.number("radius", 5, 0, 48);
        if (boss != null) {
            return context -> context.encounter().summonBoss(boss, context.center(), radius);
        }
        var minion = Minion.read(node);
        return context -> context.encounter().summon(context.boss(), minion, amount.whole(ThreadLocalRandom.current()), context.center(), radius);
    }

    private static Effect sound(Node node) {
        node.requiredText("sound");
        var key = node.sound("sound");
        if (key == null) {
            return context -> { };
        }
        var sound = Sound.sound(key, Sound.Source.HOSTILE, (float) node.number("volume", 1, 0, 10), (float) node.number("pitch", 1, 0.5, 2));
        return context -> context.encounter().play(sound, context.center());
    }

    private static Effect particle(Node node) {
        var particle = node.particle("particle", Particle.CLOUD);
        var color = node.find("color", Color.fromRGB(0xFFFFFF), Telegraph::color, "a color such as #FF3B30");
        var count = node.whole("count", 1, 1, 200);
        var spread = node.number("spread", 0.2, 0, 16);
        var speed = node.number("speed", 0.02, 0, 4);
        var place = node.option("at", Place.class, Place.AREA);
        var height = node.number("height", 0.2, -8, 32);
        if (!Telegraph.plain(particle)) {
            node.problem("particle", "needs more data than can be given here");
        }
        return context -> {
            for (var at : places(context, place, 48)) {
                context.encounter().show(particle, at.add(0, height, 0), count, spread, speed, color);
            }
        };
    }

    /** Places in the world for an effect. All of them are copies. */
    private static List<Location> places(SkillContext context, Place place, int most) {
        return switch (place) {
            case CENTER -> List.of(context.center().clone());
            case BOSS -> List.of(context.boss().location());
            case TARGETS -> context.targets().get().stream().map(LivingEntity::getLocation).toList();
            case AREA -> context.shape().filling(context.direction(), most).stream().map(point -> context.center().clone().add(point)).toList();
            case OUTLINE -> context.shape().outline(context.direction(), most).stream().map(point -> context.center().clone().add(point)).toList();
            case RANDOM -> {
                var points = context.shape().filling(context.direction(), 400);
                yield points.isEmpty() ? List.of(context.center().clone())
                        : List.of(context.center().clone().add(points.get(ThreadLocalRandom.current().nextInt(points.size()))));
            }
        };
    }

    private static Effect message(Node node, Type type) {
        var text = node.message(type == Type.TITLE ? "title" : "text", "");
        var subtitle = type == Type.TITLE ? node.message("subtitle", "") : null;
        if (type != Type.TITLE && !node.has("text")) {
            node.problem("text", "is missing");
        }
        return context -> {
            for (var player : context.encounter().audience()) {
                switch (type) {
                    case TITLE -> player.showTitle(Title.title(text, subtitle));
                    case ACTION_BAR -> player.sendActionBar(text);
                    default -> player.sendMessage(text);
                }
            }
        };
    }

    private static Effect hazard(Node node, List<Action> inner) {
        inner.addAll(readAll(node, "actions"));
        if (inner.isEmpty()) {
            node.problem("actions", "is missing. A hazard does nothing by itself");
        }
        var particle = node.particle("particle", Particle.FLAME);
        if (!Telegraph.plain(particle)) {
            node.problem("particle", "needs more data than can be given here");
        }
        var zone = new Hazards.Zone(node.number("radius", 3, 0.5, 32), node.ticks("arm", 20), Math.max(1, node.ticks("duration", 100)), Math.max(5, node.ticks("every", 20)),
                particle, node.find("color", Color.fromRGB(0xFF7A30), Telegraph::color, "a color such as #FF3B30"), node.flag("follows-boss", false));
        var place = node.option("at", Place.class, Place.CENTER);
        var count = node.whole("count", 1, 1, 16);
        var actions = List.copyOf(inner);
        return context -> {
            if (place == Place.RANDOM) {
                for (int i = 0; i < count; i++) {
                    context.encounter().hazards().create(context, places(context, place, 1).getFirst(), zone, actions);
                }
            } else {
                places(context, place, count).forEach(at -> context.encounter().hazards().create(context, at, zone, actions));
            }
        };
    }

    private static Effect blocks(Node node) {
        var block = node.material("block", null);
        if (block == null || !block.isBlock() || block.hasGravity() || forbidden(block)) {
            node.problem("block", "must be a solid block without gravity and without a content");
        }
        var place = node.option("at", Place.class, Place.OUTLINE);
        var height = node.whole("height", 1, 1, 8);
        var duration = node.ticks("duration", 100);
        var surface = node.flag("replace-ground", false);
        var most = node.whole("most", 48, 1, 256);
        return context -> {
            if (block != null) {
                context.encounter().placeBlocks(places(context, place, most), block, height, duration, surface);
            }
        };
    }

    /** Blocks that could be used to get items or to change the world for good. */
    private static boolean forbidden(Material block) {
        return block == Material.TNT || block == Material.SPAWNER || block == Material.WATER || block == Material.LAVA || block == Material.FIRE
                || block.name().contains("COMMAND") || block.name().contains("PORTAL") || block.name().contains("SHULKER") || block.name().contains("CHEST")
                || block == Material.STRUCTURE_BLOCK || block == Material.JIGSAW || block == Material.BARRIER || block == Material.TRIAL_SPAWNER;
    }

    private static Effect attribute(Node node) {
        node.requiredText("attribute");
        var attribute = node.registered("attribute", RegistryKey.ATTRIBUTE, Attribute.MOVEMENT_SPEED);
        var operation = node.option("operation", AttributeModifier.Operation.class, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        var value = node.requiredNumber("value", -100, 100);
        var duration = node.ticks("duration", 100);
        return context -> context.boss().modify(attribute, operation, value, duration);
    }

    private static Effect threat(Node node, int sign) {
        var amount = node.number("amount", 0, 0, 1_000_000);
        var forced = node.ticks("force", 0);
        return context -> {
            var boss = context.boss();
            for (var target : context.targets().get()) {
                boss.threat().add(target.getUniqueId(), sign * (amount == 0 ? boss.threat().of(target.getUniqueId()) : amount));
                if (forced > 0 && sign > 0) {
                    boss.threat().force(target.getUniqueId(), boss.age(), forced);
                }
            }
        };
    }

    private static Effect leap(Node node) {
        var lift = node.number("lift", 0.7, 0, 3);
        var most = node.number("speed", 1.6, 0.1, 4);
        var back = node.flag("back", false);
        return context -> {
            var entity = context.boss().entity();
            var way = context.center().toVector().subtract(entity.getLocation().toVector()).setY(0);
            if (back) {
                way = context.direction().clone().multiply(-most * 6);
            }
            // How long it is in the air follows from how high it jumps.
            var ticks = Math.max(8, lift * 24);
            var velocity = way.multiply(1 / ticks * 1.6);
            if (velocity.length() > most) {
                velocity.normalize().multiply(most);
            }
            entity.setVelocity(velocity.setY(lift));
        };
    }

    private static Effect shield(Node node, List<Action> inner) {
        inner.addAll(readAll(node, "on-break"));
        var percent = node.number("percent", 0, 0, 100) / 100;
        var amount = node.number("amount", 0, 0, 1_000_000);
        var duration = node.ticks("duration", 200);
        if (amount == 0 && percent == 0) {
            node.problem("amount", "is missing. Give an amount or a percent");
        }
        var broken = List.copyOf(inner);
        return context -> context.boss().shield(amount + percent * context.boss().maxHealth(), duration, () -> run(broken, context));
    }

    private static Effect lightning(Node node) {
        var place = node.option("at", Place.class, Place.TARGETS);
        return context -> places(context, place, 8).forEach(at -> at.getWorld().strikeLightningEffect(at));
    }

    private static Effect animation(Node node) {
        var name = node.requiredText("name");
        return context -> context.boss().animate(name);
    }

    private static Effect event(Node node) {
        var name = node.requiredText("name");
        return context -> context.encounter().event(name);
    }

    /** The point that lies in this direction, for the start of an area. */
    static Vector flat(Vector direction) {
        var flat = direction.clone().setY(0);
        return flat.lengthSquared() < 1e-6 ? new Vector(0, 0, 1) : flat.normalize();
    }
}
