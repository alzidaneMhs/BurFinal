package io.github.azenenen.burfinal.sim;

import java.util.EnumMap;
import java.util.Map;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.mockbukkit.mockbukkit.entity.LivingEntityMock;

/** Damage as on a server: the events decide how much health is really lost. MockBukkit always takes the original amount. */
public final class Hits {

    private Hits() {}

    @SuppressWarnings({"deprecation", "removal"})
    static void hit(LivingEntityMock victim, double amount, Object by) {
        if (victim.isDead() || !victim.isValid() || victim.isInvulnerable()) {
            return;
        }
        var source = by instanceof DamageSource given ? given : by instanceof Entity entity
                ? DamageSource.builder(entity instanceof Player ? DamageType.PLAYER_ATTACK : DamageType.MOB_ATTACK).withDirectEntity(entity).withCausingEntity(entity).build()
                : DamageSource.builder(DamageType.GENERIC).build();
        var parts = new EnumMap<EntityDamageEvent.DamageModifier, Double>(Map.of(EntityDamageEvent.DamageModifier.BASE, amount));
        var functions = new EnumMap<EntityDamageEvent.DamageModifier, com.google.common.base.Function<? super Double, Double>>(
                Map.of(EntityDamageEvent.DamageModifier.BASE, value -> value));
        var direct = source.getDirectEntity();
        var event = direct == null ? new EntityDamageEvent(victim, EntityDamageEvent.DamageCause.CUSTOM, source, parts, functions)
                : new EntityDamageByEntityEvent(direct, victim, EntityDamageEvent.DamageCause.ENTITY_ATTACK, source, parts, functions, false);
        if (!event.callEvent()) {
            return;
        }
        victim.setLastDamageCause(event);
        if (source.getCausingEntity() instanceof Player player) {
            victim.setKiller(player);
        }
        victim.setHealth(Math.max(0, victim.getHealth() - Math.max(0, event.getFinalDamage())));
    }
}
