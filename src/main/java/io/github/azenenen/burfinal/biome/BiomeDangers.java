package io.github.azenenen.burfinal.biome;

import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.encounter.EncounterDefinition;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.entity.EntityFactory;
import io.github.azenenen.burfinal.integration.Regions;
import io.github.azenenen.burfinal.spawn.Schedules;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.function.Supplier;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Warden;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.slf4j.Logger;

/** What a biome does to those who stay in it: its hazards, its roaming bosses and its limit for wardens. */
public final class BiomeDangers implements Listener {

    /** How long somebody has been in a biome, and how long each hazard has already gone on. */
    private static final class Stay {
        private final String biome;
        private final Map<String, Integer> hazards = new HashMap<>();
        private int ticks;
        private int untilBoss;

        private Stay(String biome) {
            this.biome = biome;
        }
    }

    private final Supplier<Content> content;
    private final Encounters encounters;
    private final Schedules places;
    private final Logger logger;
    private final Random random = new Random();
    private final Map<UUID, Stay> stays = new HashMap<>();
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<String, Long> wardens = new HashMap<>();
    private Regions regions = Regions.NONE;

    /** @param places finds a safe place in the open */
    public BiomeDangers(Supplier<Content> content, Encounters encounters, Schedules places, Logger logger) {
        this.content = content;
        this.encounters = encounters;
        this.places = places;
        this.logger = logger;
    }

    public void regions(Regions regions) {
        this.regions = regions;
    }

    /** @param passed ticks since the last call */
    public void stay(Player player, BiomeDefinition biome, int passed) {
        var stay = stays.get(player.getUniqueId());
        if (stay == null || !stay.biome.equals(biome.id())) {
            stay = new Stay(biome.id());
            stays.put(player.getUniqueId(), stay);
        }
        stay.ticks += passed;
        if (player.getGameMode() != GameMode.SURVIVAL && player.getGameMode() != GameMode.ADVENTURE) {
            return;
        }
        if (content.get().settings().hazards() && !player.isInvulnerable() && regions.allowsHazards(player)) {
            for (var hazard : biome.hazards()) {
                hazard(player, hazard, stay, passed);
            }
        }
        if (content.get().settings().roaming()) {
            roam(player, biome, stay, passed);
        }
    }

    public void left(Player player) {
        stays.remove(player.getUniqueId());
    }

    private void hazard(Player player, Hazard hazard, Stay stay, int passed) {
        if (!hazard.when().test(player) || hazard.protection().covers(player)) {
            // It gets better faster than it got worse.
            stay.hazards.computeIfPresent(hazard.id(), (id, before) -> before <= passed * 3 ? null : Math.min(before, hazard.grace()) - passed * 3);
            return;
        }
        var before = stay.hazards.getOrDefault(hazard.id(), 0);
        var now = before + passed;
        stay.hazards.put(hazard.id(), now);
        if (before == 0) {
            player.sendMessage(hazard.warning());
        }
        if (hazard.particle() != null) {
            player.spawnParticle(hazard.particle(), player.getLocation().add(0, 1, 0), 8, 1.2, 0.8, 1.2, 0.02);
        }
        if (now < hazard.grace()) {
            return;
        }
        // How often it should have happened until now, compared to the last time.
        if (before < hazard.grace() || (now - hazard.grace()) / hazard.every() > (before - hazard.grace()) / hazard.every()) {
            player.addPotionEffects(hazard.effects());
            if (hazard.freeze() > 0) {
                player.setFreezeTicks(Math.min(player.getMaxFreezeTicks() + 100, Math.max(player.getFreezeTicks(), 0) + hazard.freeze()));
            }
            if (hazard.strike()) {
                player.getWorld().strikeLightningEffect(player.getLocation());
            }
            if (hazard.damage() > 0) {
                player.damage(hazard.damage(), DamageSource.builder(hazard.strike() ? DamageType.LIGHTNING_BOLT : DamageType.MAGIC).build());
            }
        }
    }

    // --- Bosses in the open ---

    private void roam(Player player, BiomeDefinition biome, Stay stay, int passed) {
        for (var rule : biome.roaming()) {
            if (stay.ticks < rule.afterEntering() || (stay.untilBoss -= passed) > 0) {
                continue;
            }
            stay.untilBoss = rule.every();
            var key = rule.boss() + "|" + player.getWorld().getKey();
            if (random.nextDouble() >= rule.chance() || cooldowns.getOrDefault(key, 0L) > System.currentTimeMillis() || !rule.when().at(player.getLocation())
                    || encounters.running().stream().anyMatch(encounter -> encounter.takesPart(player.getUniqueId()))
                    || encounters.bosses().stream().filter(boss -> boss.definition().id().equals(rule.boss()) && boss.location().getWorld().equals(player.getWorld())).count() >= rule.limit()) {
                continue;
            }
            appear(player, biome, rule, key);
        }
    }

    private void appear(Player player, BiomeDefinition biome, BiomeDefinition.Roaming rule, String key) {
        var place = places.near(player, rule.distance().least(), rule.distance().most()).filter(spot -> biome.id().equals(biomeAt(spot))).orElse(null);
        if (place == null) {
            return;
        }
        var start = encounters.start(EncounterDefinition.simple(rule.boss(), EncounterDefinition.Trigger.WORLD_REGION, null), place, null);
        if (start.started()) {
            cooldowns.put(key, System.currentTimeMillis() + rule.cooldown());
        } else if (encounters.debug()) {
            logger.info("[debug] {} did not appear in {}: {}", rule.boss(), biome.id(), io.github.azenenen.burfinal.util.Text.plain(start.problem()));
        }
    }

    private static String biomeAt(Location place) {
        return place.getBlock().getBiome().getKey().asString();
    }

    // --- Wardens ---

    /** Only for wardens that come by themselves in a biome with such a rule. Those of commands and other plugins are left alone. */
    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getEntityType() != EntityType.WARDEN || event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM
                || event.getSpawnReason() == CreatureSpawnEvent.SpawnReason.COMMAND || EntityFactory.owned(event.getEntity())) {
            return;
        }
        var biome = event.getLocation().getBlock().getBiome().getKey();
        var definition = biome.getNamespace().equals(Node.NAMESPACE) ? content.get().biomes().get(biome.asString()) : null;
        if (definition == null || definition.warden() == null) {
            return;
        }
        var rule = definition.warden();
        var world = event.getLocation().getWorld();
        var others = world.getEntitiesByClass(Warden.class).stream().filter(Entity::isValid).toList();
        var key = world.getKey().asString();
        if (others.size() >= rule.limit() || wardens.getOrDefault(key, 0L) > System.currentTimeMillis()
                || others.stream().anyMatch(other -> other.getLocation().distanceSquared(event.getLocation()) < rule.distance() * rule.distance())) {
            event.setCancelled(true);
        } else {
            wardens.put(key, System.currentTimeMillis() + rule.cooldown());
        }
    }
}
