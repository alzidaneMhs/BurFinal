package io.github.azenenen.burfinal.encounter;

import io.github.azenenen.burfinal.api.EncounterState;
import io.github.azenenen.burfinal.boss.Boss;
import io.github.azenenen.burfinal.combat.CombatMode;
import io.github.azenenen.burfinal.combat.Damage;
import io.github.azenenen.burfinal.combat.DamageTag;
import io.github.azenenen.burfinal.entity.EntityFactory;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Vex;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityTeleportEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.entity.SlimeSplitEvent;
import org.bukkit.event.entity.PlayerLeashEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;

/**
 * Connects fights with what happens in the world.
 *
 * <p>A hit on a boss is calculated once: Minecraft and other plugins come first, BurCore among them, then BurFinal applies what
 * protects the boss, at the priority {@code HIGHEST}. A hit by a boss is either a blow of Minecraft or the damage of a skill, and
 * never both.
 */
public final class FightListener implements Listener {

    private final Encounters encounters;
    private final Map<UUID, Long> told = new HashMap<>();
    private Damage dealing;
    private LivingEntity victim;
    private boolean landed;
    private boolean reduced;

    FightListener(Encounters encounters) {
        this.encounters = encounters;
    }

    /** Deals damage of a skill. @return whether it hurt after everybody had a say in it */
    boolean deal(Damage damage, LivingEntity target, Runnable hit) {
        var before = dealing;
        var other = victim;
        dealing = damage;
        victim = target;
        landed = false;
        try {
            hit.run();
            return landed;
        } finally {
            dealing = before;
            victim = other;
        }
    }

    /** The damage of a skill that is being dealt at this moment, or {@code null}. */
    public Damage dealing() {
        return dealing;
    }

    /** The same, if this is who it is dealt to. Somebody who is hit can hit back at once, and that is no skill. */
    public Damage dealingTo(Entity target) {
        return target.equals(victim) ? dealing : null;
    }

    /** BurCore has already applied what protects the boss from the hit that is being calculated. */
    public void reduced() {
        reduced = true;
    }

    /** The boss whose entity this is. */
    public Optional<Boss> boss(Entity entity) {
        return encounters.of(entity).map(encounter -> encounter.bossOf(entity));
    }

    private static Player player(Entity cause) {
        if (cause instanceof Player player) {
            return player;
        }
        return cause instanceof Tameable pet && pet.getOwner() instanceof Player owner ? owner : null;
    }

    // --- Damage ---

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamageBegins(EntityDamageEvent event) {
        reduced = false;
        if (!EntityFactory.owned(event.getEntity())) {
            return;
        }
        var encounter = encounters.of(event.getEntity());
        if (encounter.isEmpty()) {
            return;
        }
        var by = player(event.getDamageSource().getCausingEntity());
        if (encounter.get().hitWard(event.getEntity(), by)) {
            event.setCancelled(true);
            return;
        }
        var boss = encounter.get().bossOf(event.getEntity());
        if (event.getCause() == EntityDamageEvent.DamageCause.KILL) {
            return;
        }
        if (by != null && !encounter.get().fights(by) && !encounter.get().admit(by)) {
            event.setCancelled(true);
            tell(by, encounter.get());
        } else if (boss != null && by == null && !allowed(event, boss)) {
            event.setCancelled(true);
        } else if (boss == null && by == null && event.getDamageSource().getCausingEntity() != null && EntityFactory.owned(event.getDamageSource().getCausingEntity())) {
            // They do not hurt each other by accident.
            event.setCancelled(true);
        } else if (boss != null && boss.invulnerable()) {
            event.setCancelled(true);
        }
    }

    /** Damage that nobody has done directly. */
    private static boolean allowed(EntityDamageEvent event, Boss boss) {
        return switch (event.getCause()) {
            case VOID -> {
                boss.encounter().move(boss.entity(), boss.home());
                yield false;
            }
            case SUFFOCATION, CRAMMING, FALL, DROWNING, DRYOUT, FLY_INTO_WALL -> false;
            case FIRE_TICK, POISON, WITHER -> boss.lastHitter() != null || boss.definition().environment();
            default -> boss.definition().environment() && event.getDamageSource().getCausingEntity() == null;
        };
    }

    private void tell(Player player, Encounter encounter) {
        var now = System.currentTimeMillis();
        if (now - told.getOrDefault(player.getUniqueId(), 0L) > 5_000) {
            told.put(player.getUniqueId(), now);
            encounter.content().messages().actionBar(player, "encounter.not-part");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBossDamage(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.KILL || !EntityFactory.owned(event.getEntity())) {
            return;
        }
        var boss = boss(event.getEntity()).orElse(null);
        if (boss == null) {
            return;
        }
        var by = player(event.getDamageSource().getCausingEntity());
        if (by == null) {
            by = boss.lastHitter();
        }
        var arrived = Damage.valid(event.getFinalDamage());
        var left = reduced ? arrived : arrived * boss.factor(DamageTag.of(event), by == null || boss.definition().rules().factors().isEmpty() ? Set.of() : encounters.sources(by));
        left = boss.throughShield(boss.cap(left, by == null ? null : by.getUniqueId()));
        // The entity loses the same part of its health as the boss. That is exact as long as it can store all of it.
        var entity = (LivingEntity) event.getEntity();
        var share = left * entity.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue() / boss.maxHealth();
        var factor = event.getDamage() / event.getFinalDamage();
        // Some plugins kill with the largest number there is, which cannot be multiplied with anything.
        event.setDamage(arrived <= 0 || share >= entity.getHealth() - 0.5 ? 0 : Double.isFinite(factor) ? share * factor : share);
        if (left <= 0) {
            return;
        }
        var encounter = boss.encounter();
        encounter.damaged(by, Math.min(left, boss.health()));
        if (boss.hurt(left, by)) {
            encounter.beaten(boss, by);
        }
    }

    /** Hits by bosses and their helpers. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHit(EntityDamageEvent event) {
        var cause = event.getDamageSource().getCausingEntity();
        if (cause == null || !EntityFactory.owned(cause)) {
            return;
        }
        var encounter = encounters.of(cause).orElse(null);
        if (encounter == null || !(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!encounter.fights(player) && !encounter.admit(player)) {
            event.setCancelled(true);
            return;
        }
        var boss = encounter.bossOf(cause);
        if (boss != null && dealing == null && boss.definition().mode() == CombatMode.FULLY_CUSTOM) {
            // In this mode every hit comes from the file.
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent event) {
        if (dealing != null && event.getEntity().equals(victim)) {
            landed = true;
        }
        var cause = event.getDamageSource().getCausingEntity();
        if (event.getEntity() instanceof Player player && cause != null && EntityFactory.owned(cause)) {
            encounters.of(cause).ifPresent(encounter -> encounter.tanked(player, event.getFinalDamage()));
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDeath(EntityDeathEvent event) {
        if (!EntityFactory.owned(event.getEntity())) {
            return;
        }
        // What bosses give comes from their reward table, and what their helpers drop would be a farm.
        event.getDrops().clear();
        event.setDroppedExp(0);
        encounters.of(event.getEntity()).ifPresent(encounter -> {
            var boss = encounter.bossOf(event.getEntity());
            if (boss != null && boss.state().alive()) {
                encounter.finish(EncounterState.CANCELLED, boss.definition().id() + " was killed by a command or another plugin");
            } else {
                encounter.died(event.getEntity(), event.getEntity().getKiller());
            }
        });
    }

    // --- Things that creatures of a fight must not do ---

    private static void refuse(Entity entity, Cancellable event) {
        if (EntityFactory.owned(entity)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetLivingEntityEvent event) {
        if (event.getTarget() == null || !EntityFactory.owned(event.getEntity())) {
            return;
        }
        encounters.of(event.getEntity()).ifPresent(encounter -> {
            var boss = encounter.bossOf(event.getEntity());
            if (!encounter.fights(event.getTarget()) || boss != null && boss.target() != null && !boss.target().equals(event.getTarget())) {
                event.setCancelled(true);
            }
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        if (EntityFactory.owned(event.getEntity())) {
            event.blockList().clear();
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrime(ExplosionPrimeEvent event) {
        if (EntityFactory.owned(event.getEntity())) {
            event.setFire(false);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent event) {
        if (event.getEntity().getShooter() instanceof Entity shooter && EntityFactory.owned(shooter)) {
            adopt(event.getEntity(), shooter);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getEntity() instanceof Vex vex && vex.getSummoner() != null && EntityFactory.owned(vex.getSummoner())) {
            adopt(vex, vex.getSummoner());
        }
    }

    private void adopt(Entity entity, Entity owner) {
        encounters.of(owner).ifPresent(encounter -> {
            entity.setPersistent(false);
            entity.getPersistentDataContainer().set(EntityFactory.OWNER, PersistentDataType.STRING, encounter.id().toString());
            encounter.own(entity);
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        refuse(event.getEntity(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSplit(SlimeSplitEvent event) {
        refuse(event.getEntity(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTransform(EntityTransformEvent event) {
        refuse(event.getEntity(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortal(EntityPortalEvent event) {
        refuse(event.getEntity(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(EntityTeleportEvent event) {
        if (event.getTo() != null && !(event.getEntity() instanceof Projectile) && EntityFactory.owned(event.getEntity())) {
            encounters.of(event.getEntity()).filter(encounter -> !encounter.arena().contains(event.getTo())).ifPresent(encounter -> event.setCancelled(true));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEnter(VehicleEnterEvent event) {
        refuse(event.getEntered(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onLeash(PlayerLeashEntityEvent event) {
        refuse(event.getEntity(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onUse(PlayerInteractEntityEvent event) {
        refuse(event.getRightClicked(), event);
    }

    // --- Players ---

    @EventHandler(priority = EventPriority.HIGH)
    public void onTouch(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND || event.getClickedBlock() == null
                || event.useInteractedBlock() == org.bukkit.event.Event.Result.DENY || event.getPlayer().isSneaking() && !event.getPlayer().getInventory().getItemInMainHand().isEmpty()) {
            return;
        }
        if (encounters.touch(event.getPlayer(), event.getClickedBlock())) {
            event.setCancelled(true);
            event.getPlayer().swingMainHand();
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        build(event.getPlayer(), event.getBlock().getLocation(), event);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (event.getBlock().getType() != Material.FIRE) {
            build(event.getPlayer(), event.getBlock().getLocation(), event);
        }
    }

    private void build(Player player, org.bukkit.Location place, Cancellable event) {
        for (var encounter : encounters.running()) {
            if (encounter.state().running() && !encounter.arena().rules().build() && encounter.arena().contains(place) && !player.hasPermission("burfinal.admin.build")) {
                event.setCancelled(true);
                encounter.content().messages().actionBar(player, "encounter.no-building");
                return;
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        told.remove(event.getPlayer().getUniqueId());
    }

    // --- Worlds ---

    /** Nothing of a fight is ever saved with the world. If something was, for example by another plugin, it is removed here. */
    @EventHandler
    public void onLoad(EntitiesLoadEvent event) {
        for (var entity : event.getEntities()) {
            if (EntityFactory.owned(entity) && encounters.of(entity).isEmpty()) {
                entity.remove();
            }
        }
    }

    @EventHandler
    public void onUnload(WorldUnloadEvent event) {
        encounters.stopIn(event.getWorld());
    }
}
