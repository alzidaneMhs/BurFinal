package io.github.azenenen.burfinal.encounter;

import io.github.azenenen.burfinal.api.BossInfo;
import io.github.azenenen.burfinal.api.EncounterState;
import io.github.azenenen.burfinal.api.event.BossRewardEvent;
import io.github.azenenen.burfinal.api.event.BossSpawnEvent;
import io.github.azenenen.burfinal.api.event.EncounterEndEvent;
import io.github.azenenen.burfinal.api.event.EncounterStartEvent;
import io.github.azenenen.burfinal.arena.Arena;
import io.github.azenenen.burfinal.arena.ArenaDefinition;
import io.github.azenenen.burfinal.arena.TemporaryBlocks;
import io.github.azenenen.burfinal.boss.Boss;
import io.github.azenenen.burfinal.boss.BossDefinition;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.entity.EntityFactory;
import io.github.azenenen.burfinal.integration.Regions;
import io.github.azenenen.burfinal.loot.LootService;
import io.github.azenenen.burfinal.model.Models;
import io.github.azenenen.burfinal.reward.Rewards;
import io.github.azenenen.burfinal.storage.Database;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.util.Text;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.slf4j.Logger;

/** All fights that are going on. Begins them, keeps them running, and writes down how they end. */
public final class Encounters implements LootService.Gate {

    /** The answer to a try to begin a fight: either the fight, or why there is none. */
    public record Start(Encounter encounter, Component problem) {
        public boolean started() {
            return encounter != null;
        }
    }

    static final String COOLDOWN = "encounter/cooldown";
    private static final String CLEARED = "encounter/cleared";

    private final Supplier<Content> content;
    private final Database database;
    private final Executor mainThread;
    private final Logger logger;
    private final EntityFactory factory;
    private final Models models;
    private final TemporaryBlocks blocks;
    private final Sites sites;
    private final Rewards rewards;
    private final FightListener listener = new FightListener(this);
    private final Map<UUID, Encounter> running = new LinkedHashMap<>();
    private final Map<String, Long> arenaCooldowns = new HashMap<>();
    private final Map<String, Site> gates = new HashMap<>();
    private final Map<EncounterState, Integer> results = new HashMap<>();
    private Regions regions = Regions.NONE;
    private Function<Player, Set<String>> sources = player -> Set.of();
    private boolean debug;
    private long tick;

    public Encounters(Supplier<Content> content, Database database, Executor mainThread, Logger logger, EntityFactory factory, Models models, TemporaryBlocks blocks,
                      Sites sites, Rewards rewards) {
        this.content = content;
        this.database = database;
        this.mainThread = mainThread;
        this.logger = logger;
        this.factory = factory;
        this.models = models;
        this.blocks = blocks;
        this.sites = sites;
        this.rewards = rewards;
    }

    /** Fights of the last time that never ended were stopped by the server. Nobody gets anything for them. */
    public void closeOld() {
        database.submit(sql -> sql.run("UPDATE encounters SET state = 'CANCELLED', ended_at = ? WHERE ended_at IS NULL", System.currentTimeMillis())).thenAcceptAsync(count -> {
            if (count > 0) {
                logger.info("{} encounters were still going on when the server stopped. They count as cancelled.", count);
            }
        }, mainThread).exceptionally(failure -> {
            logger.error("Old encounters could not be closed.", failure);
            return null;
        });
    }

    // --- Beginning ---

    private Start no(String key, Object... values) {
        return new Start(null, content.get().messages().text(key, values));
    }

    /** Begins the fight of a building. */
    public Start start(EncounterDefinition definition, Site site, Player starter) {
        var world = Bukkit.getWorld(site.world());
        if (world == null) {
            return no("encounter.not-loaded");
        }
        if (at(site).isPresent()) {
            return no("encounter.already");
        }
        var left = site.progress(COOLDOWN) - System.currentTimeMillis();
        if (left > 0) {
            return no("encounter.cooldown", "time", Text.duration(left));
        }
        if (sites.turn(site, world).isEmpty()) {
            return no("encounter.not-loaded");
        }
        var rules = arena(definition);
        var arena = rules.fixed() && world.getKey().equals(rules.world()) ? Arena.fixed(rules, world) : Arena.around(rules, world, site);
        return start(definition, site, arena, spawnPoint(definition, site, world), starter);
    }

    /** Begins a fight somewhere, for example because of a command or a schedule. */
    public Start start(EncounterDefinition definition, Location place, Player starter) {
        var rules = arena(definition);
        if (!rules.fixed()) {
            return start(definition, null, Arena.around(rules, place, Math.max(24, content.get().bosses().get(definition.boss()).leash())), place, starter);
        }
        var world = Bukkit.getWorld(rules.world());
        if (world == null) {
            return no("encounter.not-loaded");
        }
        var spawn = rules.spawn();
        return start(definition, null, Arena.fixed(rules, world), new Location(world, spawn[0], spawn[1], spawn[2]), starter);
    }

    /** Where the fight of an encounter begins that belongs to a fixed place, or nothing if it can be anywhere. */
    public Optional<Location> fixedPlace(EncounterDefinition definition) {
        var rules = arena(definition);
        var world = rules.fixed() ? Bukkit.getWorld(rules.world()) : null;
        return world == null ? Optional.empty() : Optional.of(new Location(world, rules.spawn()[0], rules.spawn()[1], rules.spawn()[2]));
    }

    private ArenaDefinition arena(EncounterDefinition definition) {
        var id = definition.arena();
        if (id == null) {
            var boss = content.get().bosses().get(definition.boss());
            id = boss == null ? null : boss.arena();
        }
        return id == null ? ArenaDefinition.DEFAULT : content.get().arenas().getOrDefault(id, ArenaDefinition.DEFAULT);
    }

    private static Location spawnPoint(EncounterDefinition definition, Site site, World world) {
        var places = site.markers(world, definition.spawn());
        if (places.isEmpty()) {
            return site.center(world);
        }
        var at = places.getFirst().getLocation().add(0.5, 0, 0.5);
        // Markers lie in the floor or on it.
        return places.getFirst().isCollidable() ? at.add(0, 1, 0) : at;
    }

    private Start start(EncounterDefinition definition, Site site, Arena arena, Location spawn, Player starter) {
        var now = content.get();
        var limits = now.settings().limits();
        if (!now.bosses().containsKey(definition.boss())) {
            return no("encounter.no-boss", "boss", definition.boss());
        }
        if (!spawn.isChunkLoaded()) {
            return no("encounter.not-loaded");
        }
        if (!arena.world().getWorldBorder().isInside(spawn) || spawn.getY() < arena.world().getMinHeight() || spawn.getY() >= arena.world().getMaxHeight()) {
            return no("encounter.outside-world");
        }
        if (running.size() >= limits.encounters() || running.values().stream().filter(one -> one.arena().world().equals(arena.world())).count() >= limits.encountersPerWorld()) {
            return no("encounter.limit");
        }
        var rules = arena.rules();
        if (rules.fixed()) {
            var left = arenaCooldowns.getOrDefault(rules.id(), 0L) - System.currentTimeMillis();
            if (left > 0) {
                return no("encounter.cooldown", "time", Text.duration(left));
            }
            if (running.values().stream().filter(one -> one.arena().rules().id().equals(rules.id())).count() >= rules.atOnce()) {
                return no("encounter.already");
            }
        }
        if (!regions.allowsBosses(spawn)) {
            return no("encounter.region");
        }
        if (definition.rules().leastPlayers() > 1) {
            var there = arena.world().getPlayers().stream().filter(player -> arena.contains(player.getLocation())).count();
            if (there < definition.rules().leastPlayers()) {
                return no("encounter.few-players", "players", definition.rules().leastPlayers());
            }
        }
        if (!new EncounterStartEvent(definition.id(), spawn.clone(), starter).callEvent()) {
            return no("encounter.refused");
        }
        var encounter = new Encounter(definition, now, this, site, arena, spawn);
        running.put(encounter.id(), encounter);
        logger.info("Encounter {} ({}) has begun at {} {} {} in {}{}.", definition.id(), encounter.id(), spawn.getBlockX(), spawn.getBlockY(), spawn.getBlockZ(),
                arena.world().getKey(), starter == null ? "" : ", started by " + starter.getName());
        encounter.begin(starter);
        return new Start(encounter, Component.empty());
    }

    /** A block that players can touch to begin a fight or to go on with it. */
    public record Touchable(Block block, Stage stage) {}

    /** What players can touch in a building at the moment. Also while it is quiet there: {@link #cooldown} tells for how long. */
    public List<Touchable> touchable(Site site, World world) {
        var current = at(site);
        if (current.isPresent()) {
            return current.get().touchable();
        }
        var definition = content.get().encounterOf(site.blueprint().id());
        if (definition == null || !definition.trigger().touched() || sites.turn(site, world).isEmpty()) {
            return List.of();
        }
        var first = definition.stages().getFirst();
        var places = site.markers(world, first.marker());
        var open = java.util.stream.IntStream.range(0, places.size()).filter(place -> !first.keep() || site.progress(StageRun.key(0, place)) == 0).mapToObj(places::get).toList();
        // If all of them were touched before, any of them goes on with the fight.
        return (open.isEmpty() ? places : open).stream().map(block -> new Touchable(block, first)).toList();
    }

    /** A player has touched a block. @return whether it belongs to a fight, so nothing else should happen with it */
    public boolean touch(Player player, Block block) {
        for (var site : sites.in(block.getChunk())) {
            if (!site.contains(block.getLocation(), 0)) {
                continue;
            }
            var current = at(site);
            if (current.isPresent()) {
                return current.get().touch(player, block);
            }
            var definition = content.get().encounterOf(site.blueprint().id());
            if (definition == null || !definition.trigger().touched()) {
                return false;
            }
            var first = definition.stages().getFirst();
            if (sites.turn(site, block.getWorld()).isEmpty() || !site.markers(block.getWorld(), first.marker()).contains(block)) {
                return false;
            }
            if (first.item() != null && !Encounter.has(player, first.item(), content.get())) {
                return true;
            }
            tell(player, start(definition, site, player));
            at(site).ifPresent(encounter -> encounter.touch(player, block));
            return true;
        }
        return false;
    }

    private void tell(Player player, Start start) {
        if (!start.started()) {
            player.sendMessage(start.problem());
        }
    }

    /** A player is in a building or close to it. */
    public void visit(Player player, Site site, boolean firstTime) {
        var definition = content.get().encounterOf(site.blueprint().id());
        if (definition == null || !definition.trigger().entered() || at(site).isPresent() || site.progress(COOLDOWN) > System.currentTimeMillis()
                || definition.trigger() == EncounterDefinition.Trigger.STRUCTURE_DISCOVERY && !firstTime) {
            return;
        }
        if (!definition.entry().isEmpty()) {
            if (sites.turn(site, player.getWorld()).isEmpty()) {
                return;
            }
            var here = player.getLocation();
            var reach = definition.entryRadius() * definition.entryRadius();
            if (site.markers(player.getWorld(), definition.entry()).stream().noneMatch(block -> block.getLocation().toCenterLocation().distanceSquared(here) <= reach)) {
                return;
            }
        }
        var start = start(definition, site, player);
        if (!start.started()) {
            // It is tried again as long as somebody is there, so it must not fill the chat.
            player.sendActionBar(start.problem());
        }
    }

    // --- Bosses ---

    /** @return {@code null} if a limit or another plugin does not allow it */
    Boss createBoss(Encounter encounter, BossDefinition definition) {
        long all = 0;
        long same = 0;
        for (var boss : bosses()) {
            all++;
            same += boss.definition().id().equals(definition.id()) ? 1 : 0;
        }
        if (all >= content.get().settings().limits().bosses() || same >= definition.limit()) {
            logger.warn("{} could not appear, because there are already {} bosses, {} of them the same.", definition.id(), all, same);
            return null;
        }
        var event = new BossSpawnEvent(info(definition), encounter.spawnPoint());
        if (!event.callEvent()) {
            trace(encounter, definition.id() + " was refused by another plugin");
            return null;
        }
        return new Boss(definition, encounter.content().skills(), encounter, factory, logger, UUID.randomUUID().getLeastSignificantBits());
    }

    public static BossInfo info(BossDefinition definition) {
        return new BossInfo(definition.id(), definition.name(), definition.category(), definition.health(), definition.phases().stream().map(phase -> phase.id()).toList(),
                List.copyOf(definition.allSkills()));
    }

    /** Lets the body of a defeated boss fall, but not in the middle of the hit that has defeated it. */
    void kill(LivingEntity body) {
        mainThread.execute(() -> {
            if (body.isValid()) {
                body.setHealth(0);
            }
        });
    }

    // --- Course ---

    public void tick() {
        tick++;
        for (var encounter : List.copyOf(running.values())) {
            try {
                encounter.tick();
            } catch (RuntimeException exception) {
                logger.error("The encounter {} has failed and is removed.", encounter.definition().id(), exception);
                remove(encounter);
            }
        }
        if (tick % 100 == 0 && !gates.isEmpty()) {
            closeGates();
        }
    }

    private void remove(Encounter encounter) {
        try {
            encounter.finish(EncounterState.CANCELLED, "an error");
            encounter.clean();
        } catch (RuntimeException exception) {
            logger.error("The encounter {} could not be removed completely.", encounter.definition().id(), exception);
        }
        running.remove(encounter.id());
    }

    static String gate(Site site) {
        return "gate/" + site.id();
    }

    /** Gates close again, but only when there is nobody left behind them. */
    private void closeGates() {
        gates.values().removeIf(site -> {
            var world = Bukkit.getWorld(site.world());
            if (at(site).isPresent() || world != null && world.getPlayers().stream().anyMatch(player -> site.contains(player.getLocation(), 6))) {
                return false;
            }
            blocks.restore(gate(site));
            return true;
        });
    }

    void finished(Encounter encounter) {
        var definition = encounter.definition();
        var state = encounter.state();
        results.merge(state, 1, Integer::sum);
        logger.info("Encounter {} ({}) is {}{}.", definition.id(), encounter.id(), state, encounter.reason().isEmpty() ? "" : ": " + encounter.reason());
        var now = System.currentTimeMillis();
        if (encounter.site() != null) {
            var site = encounter.site();
            if (blocks.has(gate(site))) {
                gates.put(site.id(), site);
            }
            if (state == EncounterState.COMPLETED) {
                sites.forget(site, "stage/");
                progress(site, COOLDOWN, now + definition.rules().cooldown());
                progress(site, CLEARED, now);
            } else if (state == EncounterState.FAILED) {
                progress(site, COOLDOWN, now + definition.rules().failureCooldown());
            }
        } else if (encounter.arena().rules().fixed() && encounter.arena().rules().cooldown() > 0) {
            arenaCooldowns.put(encounter.arena().rules().id(), now + encounter.arena().rules().cooldown());
        }
        if (encounter.main() != null) {
            store(encounter);
        }
        if (state == EncounterState.COMPLETED) {
            reward(encounter);
        }
        new EncounterEndEvent(encounter.view()).callEvent();
    }

    private void store(Encounter encounter) {
        record Row(String player, Contributions.Part part) {}
        var rows = encounter.contributions().entrySet().stream().map(entry -> new Row(entry.getKey().toString(), entry.getValue())).toList();
        var id = encounter.id().toString();
        watch(encounter, database.submit(sql -> {
            for (var row : rows) {
                sql.run("INSERT OR REPLACE INTO contributions (encounter, player, damage, tanked, objectives, seconds, score) VALUES (?, ?, ?, ?, ?, ?, ?)", id, row.player(),
                        row.part().damage(), row.part().tanked(), row.part().objectives(), row.part().seconds(), row.part().share());
            }
            return null;
        }));
    }

    void save(Encounter encounter) {
        var id = encounter.id().toString();
        var state = encounter.state();
        if (state == EncounterState.CLEANING_UP) {
            return;
        }
        var definition = encounter.definition().id();
        var site = encounter.site() == null ? null : encounter.site().id();
        var world = encounter.arena().world().getKey().asString();
        var started = encounter.started().toEpochMilli();
        var ended = state.running() ? null : System.currentTimeMillis();
        watch(encounter, database.submit(sql -> sql.run("INSERT INTO encounters (id, definition, site, world, state, started_at, ended_at) VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT (id) DO UPDATE SET state = excluded.state, ended_at = excluded.ended_at", id, definition, site, world, state.name(), started, ended)));
    }

    private void watch(Encounter encounter, java.util.concurrent.CompletableFuture<?> work) {
        work.exceptionally(failure -> {
            logger.error("The encounter {} could not be saved.", encounter.id(), failure);
            return null;
        });
    }

    private void reward(Encounter encounter) {
        var boss = encounter.main().definition();
        var shares = encounter.eligible();
        var settings = encounter.content().settings();
        if (settings.showContribution()) {
            encounter.contributions().forEach((id, part) -> {
                var player = Bukkit.getPlayer(id);
                if (player != null) {
                    encounter.content().messages().send(player, part.eligible() ? "encounter.summary" : "encounter.summary-too-little", "share",
                            Math.round(part.share() * 100), "damage", Math.round(part.damage()), "time", Text.duration(part.seconds() * 1_000L));
                }
            });
        }
        var table = boss.rewards() == null ? null : encounter.content().rewards().get(boss.rewards());
        if (table == null || shares.isEmpty()) {
            return;
        }
        var event = new BossRewardEvent(encounter.view(), table.id(), shares);
        if (event.callEvent()) {
            // Another plugin may have written anything into the map.
            event.shares().values().removeIf(share -> share == null || !Double.isFinite(share));
            rewards.grant(encounter.id(), boss.id(), table, Map.copyOf(event.shares()));
        }
    }

    void gone(Encounter encounter) {
        running.remove(encounter.id());
    }

    void progress(Site site, String name, long value) {
        if (site != null) {
            sites.progress(site, name, value);
        }
    }

    /** Makes the fight of a building possible again at once. */
    public void reset(Site site) {
        at(site).ifPresent(encounter -> {
            encounter.finish(EncounterState.CANCELLED, "reset by a command");
            encounter.clean();
        });
        sites.forget(site, "stage/");
        sites.forget(site, "encounter/");
    }

    /** @return milliseconds until the fight of a building can begin again */
    public long cooldown(Site site) {
        return Math.max(0, site.progress(COOLDOWN) - System.currentTimeMillis());
    }

    @Override
    public Optional<Component> closed(Player player, Site site) {
        var definition = site == null ? null : content.get().encounterOf(site.blueprint().id());
        if (definition == null || !definition.rules().locksLoot()) {
            return Optional.empty();
        }
        // It stays open until the boss is back.
        var cleared = site.progress(CLEARED) > 0 && site.progress(COOLDOWN) > System.currentTimeMillis();
        var boss = content.get().bosses().get(definition.boss());
        return cleared || boss == null ? Optional.empty() : Optional.of(content.get().messages().text("encounter.loot-locked", "boss", boss.name()));
    }

    /** Ends one fight without a winner. @return whether it was still going on */
    public boolean stop(UUID id, String reason) {
        var encounter = running.get(id);
        if (encounter == null || !encounter.state().running()) {
            return false;
        }
        encounter.finish(EncounterState.CANCELLED, reason);
        encounter.clean();
        return true;
    }

    /** Ends everything, because the plugin is turned off. */
    public void stopAll(String reason) {
        for (var encounter : List.copyOf(running.values())) {
            try {
                encounter.finish(EncounterState.CANCELLED, reason);
                encounter.clean();
            } catch (RuntimeException exception) {
                logger.error("The encounter {} could not be removed completely.", encounter.definition().id(), exception);
            }
        }
        running.clear();
    }

    public void stopIn(World world) {
        List.copyOf(running.values()).stream().filter(encounter -> encounter.arena().world().equals(world)).forEach(encounter -> {
            encounter.finish(EncounterState.CANCELLED, "the world is unloaded");
            encounter.clean();
        });
    }

    // --- Looking things up ---

    public Collection<Encounter> running() {
        return List.copyOf(running.values());
    }

    public Optional<Encounter> byId(UUID id) {
        return Optional.ofNullable(running.get(id));
    }

    /** The fight in a building. One that is only being cleaned up counts as well. */
    public Optional<Encounter> at(Site site) {
        return running.values().stream().filter(encounter -> encounter.site() != null && encounter.site().id().equals(site.id())).findFirst();
    }

    public List<Boss> bosses() {
        return running.values().stream().flatMap(encounter -> encounter.bosses().stream()).filter(boss -> boss.state().alive()).toList();
    }

    /** The fight to which an entity belongs. */
    public Optional<Encounter> of(Entity entity) {
        var owner = entity.getPersistentDataContainer().get(EntityFactory.OWNER, PersistentDataType.STRING);
        if (owner == null) {
            return Optional.empty();
        }
        try {
            return byId(UUID.fromString(owner));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public Map<EncounterState, Integer> results() {
        return Map.copyOf(results);
    }

    public FightListener listener() {
        return listener;
    }

    Logger logger() {
        return logger;
    }

    EntityFactory factory() {
        return factory;
    }

    Models models() {
        return models;
    }

    TemporaryBlocks blocks() {
        return blocks;
    }

    Regions regions() {
        return regions;
    }

    public void regions(Regions regions) {
        this.regions = regions;
    }

    /** What other plugins say about somebody who hits: their Path, weapon and enchantments. */
    Set<String> sources(Player player) {
        return sources.apply(player);
    }

    public void sources(Function<Player, Set<String>> sources) {
        this.sources = sources;
    }

    public boolean debug() {
        return debug;
    }

    public void debug(boolean debug) {
        this.debug = debug;
    }

    void trace(Encounter encounter, String text) {
        if (debug) {
            logger.info("[debug] {} {}: {}", encounter.definition().id(), encounter.id().toString().substring(0, 8), text);
        }
    }

    Content content() {
        return content.get();
    }
}
