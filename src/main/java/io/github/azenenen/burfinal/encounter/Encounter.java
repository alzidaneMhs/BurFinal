package io.github.azenenen.burfinal.encounter;

import io.github.azenenen.burfinal.api.BossSnapshot;
import io.github.azenenen.burfinal.api.BossState;
import io.github.azenenen.burfinal.api.ContributionSnapshot;
import io.github.azenenen.burfinal.api.EncounterSnapshot;
import io.github.azenenen.burfinal.api.EncounterState;
import io.github.azenenen.burfinal.api.event.BossDefeatEvent;
import io.github.azenenen.burfinal.arena.Arena;
import io.github.azenenen.burfinal.arena.ArenaDefinition.Edge;
import io.github.azenenen.burfinal.boss.Boss;
import io.github.azenenen.burfinal.combat.Damage;
import io.github.azenenen.burfinal.combat.DamageTag;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.item.Items;
import io.github.azenenen.burfinal.model.Models;
import io.github.azenenen.burfinal.skill.Hazards;
import io.github.azenenen.burfinal.skill.Minion;
import io.github.azenenen.burfinal.skill.Projectiles;
import io.github.azenenen.burfinal.skill.Telegraph;
import io.github.azenenen.burfinal.spawn.SafeSpot;
import io.github.azenenen.burfinal.structure.Site;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;

/**
 * One fight, from its first stage until everything of it is gone. It works with the files as they were when it began, and nothing
 * in the world is left when it ends: whatever it has created is written down in {@code owned} first.
 */
public final class Encounter {

    /** Somebody who takes part. */
    private static final class Fighter {
        private final UUID id;
        private boolean inside;
        private int outside;
        private long gone = -1;
        private int still;
        private float yaw;
        private float pitch;
        private boolean warned;

        private Fighter(UUID id) {
            this.id = id;
        }
    }

    private record Add(LivingEntity entity, UUID boss, long until) {}

    private static final int CLOSING = 60;

    private final UUID id = UUID.randomUUID();
    private final Instant started = Instant.now();
    private final EncounterDefinition definition;
    private final Content content;
    private final Encounters encounters;
    private final Site site;
    private final Arena arena;
    private final Location spawn;
    private final Random random = new Random();
    private final Contributions contributions;
    private final Projectiles projectiles;
    private final Hazards hazards;

    private final Map<UUID, Fighter> participants = new LinkedHashMap<>();
    private final List<Boss> bosses = new ArrayList<>();
    private final List<Add> adds = new ArrayList<>();
    private final Map<UUID, Integer> wards = new HashMap<>();
    private final Map<UUID, Entity> owned = new HashMap<>();
    private final Map<String, Integer> events = new HashMap<>();

    private EncounterState state = EncounterState.PREPARING;
    private EncounterState resume = EncounterState.PREPARING;
    private List<Player> fighters = List.of();
    private List<Player> audience = List.of();
    private Boss main;
    private StageRun stage;
    private int stages;
    private int delay = -1;
    private long age;
    private int empty;
    private int paused;
    private int closing;
    private int defeated;
    private int blocks;
    private String party;
    private String reason = "";

    Encounter(EncounterDefinition definition, Content content, Encounters encounters, Site site, Arena arena, Location spawn) {
        this.definition = definition;
        this.content = content;
        this.encounters = encounters;
        this.site = site;
        this.arena = arena;
        this.spawn = spawn;
        this.contributions = new Contributions(content.settings().contribution());
        this.projectiles = new Projectiles(content.settings().limits().projectiles());
        this.hazards = new Hazards(content.settings().limits().hazards());
    }

    // --- Course ---

    private void become(EncounterState next) {
        if (!state.canBecome(next)) {
            throw new IllegalStateException("The encounter " + definition.id() + " cannot go from " + state + " to " + next);
        }
        encounters.trace(this, state + " -> " + next);
        state = next;
        encounters.save(this);
    }

    /** @param starter who has begun it, or {@code null} */
    void begin(Player starter) {
        if (starter != null) {
            party = team(starter);
            admit(starter);
        }
        look();
        stage = nextStage();
        say(definition.texts().warning());
    }

    private StageRun nextStage() {
        if (stages >= definition.stages().size()) {
            return null;
        }
        var next = definition.stages().get(stages);
        var places = site == null ? List.<Block>of() : site.markers(arena.world(), next.marker());
        var run = new StageRun(this, next, stages, places, random);
        stages++;
        if (places.isEmpty() && (next.type() == Stage.Type.TOUCH || next.type() == Stage.Type.SEQUENCE)) {
            encounters.logger().warn("The structure {} has no place \"{}\", so stage {} of {} is left out.", site, next.marker(), stages, definition.id());
            return nextStage();
        }
        say(next.text());
        return run;
    }

    void tick() {
        if (!state.running()) {
            bosses.forEach(Boss::tick);
            if (--closing <= 0) {
                clean();
            }
            return;
        }
        age++;
        look();
        if (state == EncounterState.PAUSED) {
            pausedTick();
            return;
        }
        if (definition.rules().timeLimit() > 0 && age >= definition.rules().timeLimit()) {
            tell("encounter.time-over");
            finish(EncounterState.FAILED, "time limit");
            return;
        }
        empty = fighters.isEmpty() ? empty + 1 : 0;
        if (empty > definition.rules().emptyAfter()) {
            leaveAlone();
            return;
        }
        if (age % 20 == 0) {
            second();
        }
        if (state == EncounterState.PREPARING) {
            prepare();
        } else {
            fight();
        }
    }

    private void prepare() {
        for (var boss : List.copyOf(bosses)) {
            boss.tick();
        }
        projectiles.tick();
        hazards.tick();
        if (stage != null) {
            stage.tick();
            if (state != EncounterState.PREPARING || !stage.finished()) {
                return;
            }
            say(stage.stage().done());
            stage.close();
            stage = nextStage();
            if (stage != null) {
                return;
            }
        }
        if (delay < 0) {
            delay = definition.delay();
        }
        if (delay-- == 0) {
            appear();
        } else if (delay % 10 == 0) {
            show(Particle.PORTAL, spawn.clone().add(0, 1, 0), 40, 1.5, 0.6, null);
        }
    }

    private void appear() {
        var boss = content.bosses().get(definition.boss());
        var place = SafeSpot.near(spawn, boss.entity().width(), boss.entity().height(), 8, 8, boss.ai().movement() != io.github.azenenen.burfinal.ai.AiProfile.Movement.FLYING,
                arena::contains).orElse(null);
        if (place == null) {
            // Better a bit squeezed at the right place than not at all.
            place = spawn.clone();
        }
        main = encounters.createBoss(this, boss);
        if (main == null) {
            fail("the boss could not be created");
            return;
        }
        bosses.add(main);
        if (!main.spawn(place)) {
            bosses.remove(main);
            fail("the server or another plugin did not allow its creature");
            return;
        }
        become(EncounterState.ACTIVE);
        createWards();
        say(definition.texts().begins());
        announce(boss.texts().appears(), "boss.appears", boss.name(), boss.texts().toServer());
    }

    /** Ends the fight because something is wrong. */
    void fail(String why) {
        encounters.logger().warn("The encounter {} was stopped: {}.", definition.id(), why);
        finish(EncounterState.CANCELLED, why);
    }

    private void fight() {
        for (var boss : List.copyOf(bosses)) {
            if (boss.state().alive() && !boss.present()) {
                boss.lose();
                if (arena.world().isChunkLoaded(boss.home().getBlockX() >> 4, boss.home().getBlockZ() >> 4) && age % 20 == 0 && !boss.comeBack()) {
                    fail(boss.definition().id() + " is gone and could not come back");
                    return;
                }
            }
            boss.tick();
        }
        projectiles.tick();
        hazards.tick();
        adds.removeIf(add -> {
            if (add.until() > 0 && age >= add.until()) {
                add.entity().remove();
            }
            return !add.entity().isValid();
        });
        if (age % 5 == 0) {
            guard();
        }
    }

    private void pausedTick() {
        if (!fighters.isEmpty()) {
            become(resume);
            empty = 0;
            tell("encounter.resumed");
        } else if (++paused > definition.rules().pauseLimit()) {
            finish(EncounterState.FAILED, "nobody came back");
        }
    }

    /** Nobody is there any more. */
    private void leaveAlone() {
        empty = 0;
        switch (definition.rules().onEmpty()) {
            case PAUSE -> {
                resume = state;
                paused = 0;
                projectiles.clear();
                hazards.clear();
                adds.forEach(add -> add.entity().remove());
                adds.clear();
                become(EncounterState.PAUSED);
                bosses.forEach(Boss::rest);
            }
            case DESPAWN, RESET -> {
                if (main != null) {
                    announce(main.definition().texts().leaves(), "boss.leaves", main.definition().name(), false);
                }
                finish(EncounterState.FAILED, "everybody has left");
            }
            case CONTINUE -> {
                // The boss stays, whoever comes.
            }
        }
    }

    /** @param result one of the three ends */
    void finish(EncounterState result, String why) {
        if (!state.running()) {
            return;
        }
        reason = why;
        if (state == EncounterState.PAUSED && result == EncounterState.COMPLETED) {
            become(resume);
        }
        become(result);
        if (stage != null) {
            stage.close();
            stage = null;
        }
        projectiles.clear();
        hazards.clear();
        if (content().settings().clearVanillaProjectiles()) {
            clearShots();
        }
        adds.forEach(add -> add.entity().remove());
        adds.clear();
        for (var boss : bosses) {
            boss.end(BossState.DESPAWNING);
        }
        say(result == EncounterState.COMPLETED ? definition.texts().won() : result == EncounterState.FAILED ? definition.texts().lost() : Component.empty());
        // The fallen boss lies there for a moment. Everything else vanishes at once.
        closing = result == EncounterState.COMPLETED ? CLOSING : 0;
        encounters.finished(this);
        if (closing == 0) {
            clean();
        }
    }

    /** Arrows and fireballs of the boss and its helpers that are still in the air. */
    private void clearShots() {
        var shooters = new HashSet<Entity>(owned.values());
        for (var shooter : shooters) {
            if (shooter.isValid()) {
                shooter.getWorld().getNearbyEntitiesByType(org.bukkit.entity.Projectile.class, shooter.getLocation(), 48).stream()
                        .filter(shot -> shot.getShooter() instanceof Entity from && shooters.contains(from)).forEach(Entity::remove);
            }
        }
    }

    /** Removes everything that is left in the world. */
    void clean() {
        if (state == EncounterState.CLEANING_UP) {
            return;
        }
        if (state.running()) {
            finish(EncounterState.CANCELLED, "stopped");
            if (state == EncounterState.CLEANING_UP) {
                return;
            }
        }
        become(EncounterState.CLEANING_UP);
        bosses.forEach(boss -> boss.remove(true));
        owned.values().forEach(Entity::remove);
        owned.clear();
        wards.clear();
        encounters.blocks().restore(id.toString());
        encounters.gone(this);
    }

    // --- People ---

    private static String team(Player player) {
        var team = Bukkit.getScoreboardManager().getMainScoreboard().getEntityTeam(player);
        return team == null ? null : team.getName();
    }

    private static boolean canFight(Player player) {
        return player.isOnline() && !player.isDead() && !player.isInvulnerable() && (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE);
    }

    private void look() {
        var here = new ArrayList<Player>();
        var watching = new ArrayList<Player>();
        for (var player : arena.world().getPlayers()) {
            var place = player.getLocation();
            if (!arena.near(place, 24)) {
                continue;
            }
            watching.add(player);
            if (canFight(player) && arena.contains(place) && (participants.containsKey(player.getUniqueId()) || admit(player))) {
                here.add(player);
            }
        }
        for (var fighter : participants.values()) {
            fighter.inside = false;
        }
        for (var player : here) {
            var fighter = participants.get(player.getUniqueId());
            fighter.inside = true;
            fighter.outside = 0;
            fighter.warned = false;
            fighter.gone = -1;
        }
        fighters = List.copyOf(here);
        audience = List.copyOf(watching);
        if (state != EncounterState.PAUSED) {
            edge();
        }
    }

    /** @return whether somebody takes part now */
    boolean admit(Player player) {
        if (participants.containsKey(player.getUniqueId())) {
            return true;
        }
        if (!state.running() || definition.rules().party() && participants.size() > 0 && (party == null || !party.equals(team(player)))) {
            return false;
        }
        if (main != null && (arena.rules().closed() || main.percent() < definition.rules().lateJoin())) {
            return false;
        }
        participants.put(player.getUniqueId(), new Fighter(player.getUniqueId()));
        if (main != null) {
            bosses.forEach(Boss::rescale);
        }
        return true;
    }

    private void edge() {
        for (var fighter : List.copyOf(participants.values())) {
            if (fighter.inside) {
                continue;
            }
            fighter.outside++;
            var player = Bukkit.getPlayer(fighter.id);
            if (player == null) {
                if (fighter.gone < 0) {
                    fighter.gone = age;
                }
                continue;
            }
            if (main == null || player.isDead() || !canFight(player) || !arena.near(player.getLocation(), 32)) {
                continue;
            }
            var rules = arena.rules();
            if (!fighter.warned && rules.edge() != Edge.IGNORE) {
                fighter.warned = true;
                content.messages().actionBar(player, "encounter.leaving");
            }
            if (rules.edge() == Edge.PUSH && fighter.outside >= rules.edgeAfter() && fighter.outside % 10 == 0) {
                // Never into nothing: whoever stands on something is only pushed, whoever falls is left alone.
                if (((org.bukkit.entity.Entity) player).isOnGround()) {
                    player.setVelocity(arena.inward(player.getLocation()).multiply(0.9).setY(0.35));
                }
            } else if (rules.edge() == Edge.LEAVE && fighter.outside >= rules.edgeAfter()) {
                bosses.forEach(boss -> boss.threat().forget(fighter.id));
            }
        }
    }

    private void second() {
        for (var player : fighters) {
            var fighter = participants.get(player.getUniqueId());
            var look = player.getLocation();
            var moved = Math.abs(look.getYaw() - fighter.yaw) > 0.5 || Math.abs(look.getPitch() - fighter.pitch) > 0.5;
            fighter.yaw = look.getYaw();
            fighter.pitch = look.getPitch();
            fighter.still = moved ? 0 : fighter.still + 1;
            if (main != null && fighter.still < content.settings().awayAfter()) {
                contributions.second(player.getUniqueId());
            }
        }
    }

    /** Whether somebody still belongs to the fight, for example for the reward. */
    private boolean stillThere(UUID player) {
        var fighter = participants.get(player);
        return fighter != null && (fighter.gone < 0 || age - fighter.gone <= definition.rules().grace());
    }

    // --- Stages ---

    /** What players have to touch now. */
    List<Encounters.Touchable> touchable() {
        return state != EncounterState.PREPARING || stage == null ? List.of() : stage.open().stream().map(block -> new Encounters.Touchable(block, stage.stage())).toList();
    }

    /** @return whether the block has something to do with the current stage */
    boolean touch(Player player, Block block) {
        return state == EncounterState.PREPARING && stage != null && canFight(player) && admit(player) && stage.touch(player, block);
    }

    /** Takes the items for something. Tells the player if they do not have them. */
    boolean pay(Player player, Stage.Item item) {
        if (!has(player, item, content)) {
            return false;
        }
        if (item.consumed()) {
            var inventory = player.getInventory();
            var left = item.amount();
            for (int slot = 0; slot < inventory.getStorageContents().length && left > 0; slot++) {
                var stack = inventory.getItem(slot);
                if (fits(stack, item.id())) {
                    var taken = Math.min(left, stack.getAmount());
                    stack.subtract(taken);
                    left -= taken;
                }
            }
        }
        return true;
    }

    /** Whether a player has the items for something. Tells them if not. */
    static boolean has(Player player, Stage.Item item, Content content) {
        int has = 0;
        for (var stack : player.getInventory().getStorageContents()) {
            has += fits(stack, item.id()) ? stack.getAmount() : 0;
        }
        if (has < item.amount()) {
            content.messages().send(player, "encounter.needs-item", "amount", item.amount(), "item", content.items().name(item.id()));
        }
        return has >= item.amount();
    }

    private static boolean fits(org.bukkit.inventory.ItemStack stack, String id) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        var own = Items.idOf(stack);
        // Something special is never taken as if it was the ordinary item.
        return own.isPresent() ? own.get().equals(id) : stack.getType().getKey().asString().equals(id);
    }

    void open(List<Block> gate) {
        if (site != null && !gate.isEmpty()) {
            encounters.blocks().change(Encounters.gate(site), gate, Material.AIR.createBlockData(), 0);
            play(Sound.sound(org.bukkit.Sound.BLOCK_IRON_DOOR_OPEN, Sound.Source.BLOCK, 2, 0.6f), gate.getFirst().getLocation().toCenterLocation());
        }
    }

    void remember(String name, long value) {
        encounters.progress(site, name, value);
    }

    // --- What bosses and skills use ---

    /** Everybody who can be hit right now. */
    public List<Player> fighters() {
        return fighters;
    }

    public boolean fights(Entity entity) {
        return entity instanceof Player player && fighters.contains(player);
    }

    /** Everybody who sees and hears the fight, also those who only watch. */
    public List<Player> audience() {
        return audience;
    }

    /** How many take part, at least 1. */
    public int players() {
        return Math.max(1, participants.size());
    }

    public List<LivingEntity> adds() {
        return adds.stream().map(Add::entity).filter(LivingEntity::isValid).toList();
    }

    public Projectiles projectiles() {
        return projectiles;
    }

    public Hazards hazards() {
        return hazards;
    }

    public Models models() {
        return encounters.models();
    }

    /**
     * Hurts somebody with a skill. Other plugins see it as normal damage by the boss and can change or cancel it. Skills ignore
     * the short protection after a hit, because a blow just before must not make a skill harmless.
     *
     * @return whether it hurt
     */
    public boolean hurt(Boss boss, LivingEntity target, Damage damage, boolean ignoresArmor) {
        if (!state.running() || !boss.present() || target instanceof Player player && !fighters.contains(player) || !target.isValid()) {
            return false;
        }
        var amount = damage.result(content.settings().mostDamage());
        if (amount <= 0) {
            return false;
        }
        var source = DamageSource.builder(DamageTag.type(damage.tags(), ignoresArmor)).withCausingEntity(boss.entity()).withDirectEntity(boss.entity()).build();
        target.setNoDamageTicks(0);
        return encounters.listener().deal(damage, target, () -> target.damage(amount, source));
    }

    /** The boss whose entity this is, or {@code null}. */
    public Boss bossOf(Entity entity) {
        for (var boss : bosses) {
            if (boss.present() && boss.entity().equals(entity)) {
                return boss;
            }
        }
        return null;
    }

    /** Brings somebody to the nearest place to there that is safe. Stays where it is if there is none. */
    public void move(LivingEntity entity, Location to) {
        var boss = bossOf(entity);
        var ground = boss == null || boss.definition().ai().movement() != io.github.azenenen.burfinal.ai.AiProfile.Movement.FLYING;
        var place = SafeSpot.near(to, entity.getWidth(), entity.getHeight(), 5, 6, ground, arena::contains);
        place.ifPresent(spot -> {
            spot.setYaw(entity.getYaw());
            entity.teleport(spot);
            entity.setFallDistance(0);
        });
    }

    /** Shows particles to the audience, and only to them. */
    public void show(Particle particle, Location at, int count, double spread, double speed, Color color) {
        for (var player : audience) {
            if (player.getWorld().equals(at.getWorld()) && player.getLocation().distanceSquared(at) < 64 * 64) {
                Telegraph.show(player, particle, at, count, spread, speed, color);
            }
        }
    }

    public void play(Sound sound, Location at) {
        for (var player : audience) {
            player.playSound(sound, at.getX(), at.getY(), at.getZ());
        }
    }

    /** Calls another boss into this fight. @return whether that was possible */
    public boolean summonBoss(String boss, Location at, double radius) {
        var definition = content.bosses().get(boss);
        if (!state.running() || definition == null) {
            return false;
        }
        var place = around(at, radius, definition.entity().width(), definition.entity().height());
        var created = encounters.createBoss(this, definition);
        if (created == null) {
            return false;
        }
        bosses.add(created);
        if (!created.spawn(place)) {
            bosses.remove(created);
            return false;
        }
        return true;
    }

    private Location around(Location at, double radius, double width, double height) {
        for (int i = 0; i < 6; i++) {
            var angle = random.nextDouble(Math.TAU);
            var distance = Math.sqrt(random.nextDouble()) * radius;
            var found = SafeSpot.near(at.clone().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance), width, height, 1, 4, true, arena::contains);
            if (found.isPresent()) {
                return found.get();
            }
        }
        return SafeSpot.near(at, width, height, 4, 6, true, arena::contains).orElse(at.clone());
    }

    /** Calls creatures that help a boss. */
    public void summon(Boss boss, Minion minion, int count, Location at, double radius) {
        var alive = (int) adds.stream().filter(add -> add.entity().isValid()).count();
        var room = Math.min(minion.most(), content.settings().limits().adds()) - alive;
        for (int i = 0; i < Math.min(count, room); i++) {
            create(minion, at, radius).ifPresent(mob -> adds.add(new Add(mob, boss.id(), minion.lifetime() == 0 ? 0 : age + minion.lifetime())));
        }
    }

    private java.util.Optional<Mob> create(Minion minion, Location at, double radius) {
        var created = encounters.factory().minion(minion, around(at, radius, 0.8 * minion.scale(), 2 * minion.scale()), id.toString());
        created.ifPresent(mob -> {
            own(mob);
            fighters.stream().min(java.util.Comparator.comparingDouble(player -> player.getLocation().distanceSquared(mob.getLocation()))).ifPresent(mob::setTarget);
        });
        return created;
    }

    /** Calls creatures for a stage. */
    List<LivingEntity> guard(Minion minion, Location at, double radius) {
        return create(minion, at, radius).map(mob -> List.<LivingEntity>of(mob)).orElse(List.of());
    }

    /** Changes blocks for a while, as far as limits and regions allow it. */
    public void placeBlocks(List<Location> places, Material material, int height, int duration, boolean surface) {
        var chosen = new ArrayList<Block>();
        var most = content.settings().limits().blocks();
        for (var place : places) {
            if (!arena.contains(place) || !place.isChunkLoaded() || !encounters.regions().allowsBlocks(place)) {
                continue;
            }
            var ground = SafeSpot.ground(place.clone().add(0, 2, 0), 6).getBlock();
            if (surface) {
                var below = ground.getRelative(0, -1, 0);
                if (below.isSolid() && blocks < most) {
                    chosen.add(below);
                    blocks++;
                }
                continue;
            }
            for (int up = 0; up < height; up++) {
                var block = ground.getRelative(0, up, 0);
                // Nobody is walled in, and nothing that is there gets lost.
                if (!block.isEmpty() || blocks >= most || !block.getWorld().getNearbyEntitiesByType(Player.class, block.getLocation().toCenterLocation(), 0.8, 1, 0.8).isEmpty()) {
                    break;
                }
                chosen.add(block);
                blocks++;
            }
        }
        encounters.blocks().change(id.toString(), chosen, material.createBlockData(), duration);
    }

    /** Something of its own has happened that phases can wait for. */
    public void event(String name) {
        events.merge(name, 1, Integer::sum);
        bosses.forEach(Boss::wake);
    }

    public int happened(String name) {
        return events.getOrDefault(name, 0);
    }

    /** How many helpers players have defeated. */
    public int addsDefeated() {
        return defeated;
    }

    /** Remembers an entity, so that it is gone when the fight is over. */
    public void own(Entity entity) {
        if (owned.size() > 400) {
            owned.values().removeIf(one -> !one.isValid());
        }
        owned.put(entity.getUniqueId(), entity);
    }

    public boolean owns(Entity entity) {
        return owned.containsKey(entity.getUniqueId());
    }

    /** Players have stopped a skill. */
    public void interrupted(Boss boss, Player by) {
        if (by != null) {
            objective(by, 2);
        }
        tell("encounter.interrupted", "boss", boss.definition().name());
        play(Sound.sound(org.bukkit.Sound.BLOCK_ANVIL_LAND, Sound.Source.HOSTILE, 0.8f, 0.7f), boss.location());
    }

    // --- Crystals that protect the boss ---

    private void createWards() {
        if (definition.wards() == null || site == null) {
            return;
        }
        for (var block : site.markers(arena.world(), definition.wards().marker())) {
            var at = block.getLocation().add(0.5, 1, 0.5);
            if (!at.isChunkLoaded()) {
                continue;
            }
            var crystal = at.getWorld().spawn(at, EnderCrystal.class, created -> {
                created.setPersistent(false);
                created.setShowingBottom(false);
                created.getPersistentDataContainer().set(io.github.azenenen.burfinal.entity.EntityFactory.OWNER, org.bukkit.persistence.PersistentDataType.STRING, id.toString());
            });
            own(crystal);
            wards.put(crystal.getUniqueId(), definition.wards().hits());
        }
        guard();
    }

    private void guard() {
        if (main == null || definition.wards() == null) {
            return;
        }
        wards.keySet().removeIf(ward -> owned.get(ward) == null || !owned.get(ward).isValid());
        main.guarded(!wards.isEmpty());
        if (main.present()) {
            for (var ward : wards.keySet()) {
                ((EnderCrystal) owned.get(ward)).setBeamTarget(main.location().subtract(0, 1, 0));
            }
        }
    }

    /** @return whether the entity is one of the crystals */
    boolean hitWard(Entity entity, Player by) {
        var left = wards.get(entity.getUniqueId());
        if (left == null) {
            return false;
        }
        if (by == null || !fighters.contains(by)) {
            return true;
        }
        var at = entity.getLocation().add(0, 1, 0);
        play(Sound.sound(org.bukkit.Sound.BLOCK_AMETHYST_CLUSTER_HIT, Sound.Source.HOSTILE, 1.5f, 0.6f + 0.2f * left), at);
        if (left > 1) {
            wards.put(entity.getUniqueId(), left - 1);
            return true;
        }
        wards.remove(entity.getUniqueId());
        entity.remove();
        show(Particle.EXPLOSION, at, 6, 0.6, 0.1, null);
        play(Sound.sound(org.bukkit.Sound.BLOCK_AMETHYST_CLUSTER_BREAK, Sound.Source.HOSTILE, 2, 0.5f), at);
        objective(by, 3);
        event("ward-broken");
        tell("encounter.ward-broken", "left", wards.size());
        guard();
        return true;
    }

    // --- What happens to bosses ---

    void damaged(Player by, double amount) {
        if (by != null && participants.containsKey(by.getUniqueId())) {
            contributions.damage(by.getUniqueId(), amount);
        }
    }

    void tanked(Player player, double amount) {
        if (participants.containsKey(player.getUniqueId())) {
            contributions.tanked(player.getUniqueId(), amount);
        }
    }

    void objective(Player player, double points) {
        if (participants.containsKey(player.getUniqueId())) {
            contributions.objective(player.getUniqueId(), points);
        }
    }

    /** An entity of this fight has died. */
    void died(LivingEntity entity, Player killer) {
        owned.remove(entity.getUniqueId());
        if (adds.removeIf(add -> add.entity().equals(entity))) {
            defeated++;
            if (killer != null) {
                objective(killer, 0.5);
            }
            bosses.forEach(Boss::wake);
        }
    }

    /** Nothing is left of the health of a boss. Called once for each of them. */
    void beaten(Boss boss, Player by) {
        if (!boss.state().alive() || !state.running()) {
            return;
        }
        var snapshot = view(boss);
        boss.end(BossState.DEFEATED);
        if (boss.present()) {
            var body = boss.entity();
            play(Sound.sound(org.bukkit.Sound.ENTITY_WITHER_DEATH, Sound.Source.HOSTILE, 1, 1.2f), body.getLocation());
            encounters.kill(body);
        }
        if (by != null) {
            objective(by, 1);
        }
        Bukkit.getPluginManager().callEvent(new BossDefeatEvent(snapshot, view()));
        if (boss == main) {
            announce(boss.definition().texts().defeated(), "boss.defeated", boss.definition().name(), boss.definition().texts().toServer());
            finish(EncounterState.COMPLETED, "");
        } else {
            event("boss-defeated");
        }
    }

    /** Whether every boss except the main one is gone. */
    boolean othersDefeated() {
        return bosses.stream().allMatch(boss -> boss == main || !boss.state().alive());
    }

    // --- Texts ---

    /** Tells something to everybody who takes part and is there. */
    void tell(String key, Object... values) {
        for (var player : audience) {
            if (participants.containsKey(player.getUniqueId())) {
                content.messages().send(player, key, values);
            }
        }
    }

    private void say(Component text) {
        if (!text.equals(Component.empty())) {
            audience.forEach(player -> player.sendMessage(text));
        }
    }

    private void announce(Component own, String key, Component boss, boolean toServer) {
        var receivers = toServer ? List.copyOf(Bukkit.getOnlinePlayers()) : audience;
        for (var player : receivers) {
            if (own.equals(Component.empty())) {
                content.messages().send(player, key, "boss", boss, "players", participants.size());
            } else {
                player.sendMessage(own);
            }
        }
    }

    // --- What others can see ---

    public UUID id() {
        return id;
    }

    public EncounterDefinition definition() {
        return definition;
    }

    public EncounterState state() {
        return state;
    }

    /** The building in which it takes place, or {@code null}. */
    public Site site() {
        return site;
    }

    public Arena arena() {
        return arena;
    }

    Location spawnPoint() {
        return spawn.clone();
    }

    public List<Boss> bosses() {
        return List.copyOf(bosses);
    }

    /** The boss that has to be defeated, or {@code null} as long as it has not appeared. */
    public Boss main() {
        return main;
    }

    public boolean debug() {
        return encounters.debug();
    }

    public Content content() {
        return content;
    }

    public Instant started() {
        return started;
    }

    /** Why it has ended, for the log. */
    public String reason() {
        return reason;
    }

    public boolean takesPart(UUID player) {
        return participants.containsKey(player);
    }

    /** The number of the current stage and how far it is, for the command. */
    public String progress() {
        return stage == null ? state == EncounterState.PREPARING ? "the boss is about to appear" : "" : "stage " + stages + " of " + definition.stages().size() + ": " + stage.stage().type() + " "
                + stage.done() + "/" + stage.all();
    }

    public Map<UUID, Contributions.Part> contributions() {
        return contributions.parts();
    }

    /** The shares of those who get a reward. */
    Map<UUID, Double> eligible() {
        var result = new HashMap<UUID, Double>();
        contributions.parts().forEach((player, part) -> {
            if (part.eligible() && stillThere(player)) {
                result.put(player, part.share());
            }
        });
        return result;
    }

    public BossSnapshot view(Boss boss) {
        var definition = boss.definition();
        return new BossSnapshot(boss.id(), definition.id(), definition.name(), definition.category(), boss.state(), boss.health(), boss.maxHealth(), boss.phases().current().id(),
                boss.phases().number(), boss.phases().count(), id, boss.present() ? boss.entity().getUniqueId() : null, boss.location());
    }

    public EncounterSnapshot view() {
        var people = new HashMap<UUID, ContributionSnapshot>();
        participants.keySet().forEach(player -> people.put(player, new ContributionSnapshot(0, 0, 0, 0, 0, false)));
        contributions.parts().forEach((player, part) -> people.put(player,
                new ContributionSnapshot(part.damage(), part.tanked(), part.objectives(), part.seconds(), part.share(), part.eligible())));
        return new EncounterSnapshot(id, definition.id(), state, arena.world().getKey(), site == null ? null : site.id(), started, bosses.stream().map(this::view).toList(), people);
    }
}
