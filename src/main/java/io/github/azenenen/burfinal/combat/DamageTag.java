package io.github.azenenen.burfinal.combat;

import java.util.EnumSet;
import java.util.Set;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Projectile;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;

/** What kind of damage something is. A hit can have several. */
public enum DamageTag {
    MELEE, PROJECTILE, MAGIC, FIRE, FROST, LIGHTNING, EXPLOSION, VOID, SOUND, FALL, ENVIRONMENT;

    /** The tags of a hit of Minecraft. */
    public static Set<DamageTag> of(EntityDamageEvent event) {
        var tags = EnumSet.noneOf(DamageTag.class);
        switch (event.getCause()) {
            case ENTITY_ATTACK, ENTITY_SWEEP_ATTACK, THORNS -> tags.add(MELEE);
            case PROJECTILE -> tags.add(PROJECTILE);
            case MAGIC, POISON, WITHER, DRAGON_BREATH -> tags.add(MAGIC);
            case FIRE, FIRE_TICK, LAVA, HOT_FLOOR, CAMPFIRE, MELTING -> tags.add(FIRE);
            case FREEZE -> tags.add(FROST);
            case LIGHTNING -> tags.add(LIGHTNING);
            case BLOCK_EXPLOSION, ENTITY_EXPLOSION -> tags.add(EXPLOSION);
            case VOID -> tags.add(VOID);
            case SONIC_BOOM -> tags.add(SOUND);
            case FALL, FLY_INTO_WALL -> tags.add(FALL);
            default -> {
                // Nothing special about it.
            }
        }
        if (event instanceof EntityDamageByEntityEvent hit) {
            if (hit.getDamager() instanceof Projectile) {
                tags.add(PROJECTILE);
            }
        } else if (event.getDamageSource().getCausingEntity() == null) {
            tags.add(ENVIRONMENT);
        }
        return tags;
    }

    /** What Minecraft calls the damage of a skill. This decides about armor, enchantments and the message after a death. */
    public static DamageType type(Set<DamageTag> tags, boolean ignoresArmor) {
        if (ignoresArmor) {
            return tags.contains(SOUND) ? DamageType.SONIC_BOOM : DamageType.INDIRECT_MAGIC;
        }
        if (tags.contains(EXPLOSION)) {
            return DamageType.EXPLOSION;
        }
        if (tags.contains(FIRE)) {
            return DamageType.UNATTRIBUTED_FIREBALL;
        }
        return tags.contains(PROJECTILE) ? DamageType.MOB_PROJECTILE : DamageType.MOB_ATTACK_NO_AGGRO;
    }
}
