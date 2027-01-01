package io.github.azenenen.burfinal.entity;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.skill.Minion;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.kyori.adventure.util.TriState;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Wither;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.persistence.PersistentDataType;
import org.slf4j.Logger;

/** The only place where entities of bosses are created. */
public final class EntityFactory {

    /** On everything that belongs to a fight, with the ID of that fight. */
    public static final NamespacedKey OWNER = new NamespacedKey(Node.NAMESPACE, "encounter");

    /** More health than this cannot be stored by Minecraft, unless the server is configured differently. */
    public static final double MOST_HEALTH = 1_024;

    private final Logger logger;

    public EntityFactory(Logger logger) {
        this.logger = logger;
    }

    public static boolean owned(Entity entity) {
        return entity.getPersistentDataContainer().has(OWNER);
    }

    /**
     * Creates the entity of a boss.
     *
     * @return empty if another plugin or the server did not allow it
     */
    public Optional<Mob> boss(EntityOptions options, Location place, String owner, Map<Attribute, Double> attributes, Consumer<Mob> prepare) {
        return spawn(options.type().getEntityClass(), place, mob -> {
            common(mob, owner);
            mob.setGlowing(options.glowing());
            mob.setSilent(options.silent());
            mob.setVisualFire(options.burning() ? TriState.TRUE : TriState.NOT_SET);
            baby(mob, options.baby());
            if (mob instanceof Slime slime) {
                slime.setSize(options.size());
            } else if (mob instanceof Phantom phantom) {
                phantom.setSize(options.size());
                phantom.setShouldBurnInDay(false);
            }
            if (mob instanceof Wither wither && wither.getBossBar() != null) {
                // BurFinal shows its own.
                wither.getBossBar().setVisible(false);
            }
            set(mob, Attribute.SCALE, options.scale());
            attributes.forEach((attribute, value) -> set(mob, attribute, value));
            options.equipment().put(mob);
            prepare.accept(mob);
        });
    }

    /** A model stands in for the creature from now on, so nothing of the creature itself may be seen. It still wears what protects it. */
    public static void disguise(Mob mob, EntityOptions options) {
        mob.setInvisible(true);
        mob.setVisualFire(TriState.NOT_SET);
        options.equipment().put(mob, true);
    }

    public Optional<Mob> minion(Minion minion, Location place, String owner) {
        return spawn(minion.type().getEntityClass(), place, mob -> {
            common(mob, owner);
            mob.setGlowing(minion.glowing());
            baby(mob, minion.baby());
            if (minion.scale() != 1) {
                set(mob, Attribute.SCALE, minion.scale());
            }
            if (minion.damage() > 0) {
                set(mob, Attribute.ATTACK_DAMAGE, minion.damage());
            }
            if (minion.speed() > 0) {
                set(mob, Attribute.MOVEMENT_SPEED, minion.speed());
            }
            if (minion.health() > 0) {
                set(mob, Attribute.MAX_HEALTH, minion.health());
                mob.setHealth(Math.min(minion.health(), mob.getAttribute(Attribute.MAX_HEALTH).getValue()));
            }
            minion.equipment().put(mob);
            if (!net.kyori.adventure.text.Component.empty().equals(minion.name())) {
                mob.customName(minion.name());
            }
        });
    }

    private static void baby(Mob mob, boolean baby) {
        if (mob instanceof Ageable ageable) {
            if (baby) {
                ageable.setBaby();
            } else {
                ageable.setAdult();
            }
        }
    }

    private static void common(Mob mob, String owner) {
        // Never saved with the world, so nothing can be left over after a crash.
        mob.setPersistent(false);
        mob.setRemoveWhenFarAway(false);
        mob.setCanPickupItems(false);
        mob.getPersistentDataContainer().set(OWNER, PersistentDataType.STRING, owner);
        if (mob instanceof Zombie zombie) {
            zombie.setShouldBurnInDay(false);
        } else if (mob instanceof org.bukkit.entity.AbstractSkeleton skeleton) {
            skeleton.setShouldBurnInDay(false);
        } else if (mob instanceof org.bukkit.entity.PiglinAbstract piglin) {
            piglin.setImmuneToZombification(true);
        } else if (mob instanceof org.bukkit.entity.Hoglin hoglin) {
            hoglin.setImmuneToZombification(true);
        }
    }

    private Optional<Mob> spawn(Class<? extends Entity> type, Location place, Consumer<Mob> prepare) {
        try {
            var mob = (Mob) place.getWorld().spawn(place, type.asSubclass(LivingEntity.class), CreatureSpawnEvent.SpawnReason.CUSTOM, false,
                    created -> prepare.accept((Mob) created));
            return mob.isValid() ? Optional.of(mob) : Optional.empty();
        } catch (IllegalArgumentException | ClassCastException exception) {
            logger.warn("A {} could not be created at {} {} {}.", type.getSimpleName(), place.getBlockX(), place.getBlockY(), place.getBlockZ(), exception);
            return Optional.empty();
        }
    }

    /** Sets the base value of an attribute, if the creature has it. Tells about it if not, because then a setting has no effect. */
    public void set(LivingEntity entity, Attribute attribute, double value) {
        var instance = entity.getAttribute(attribute);
        if (instance == null) {
            entity.registerAttribute(attribute);
            instance = entity.getAttribute(attribute);
        }
        if (instance == null) {
            logger.warn("A {} has no attribute {}, so that setting is not used.", entity.getType().key().asString(), attribute.key().asString());
            return;
        }
        instance.setBaseValue(value);
    }
}
