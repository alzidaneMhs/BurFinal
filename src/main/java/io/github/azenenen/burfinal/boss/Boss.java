package io.github.azenenen.burfinal.boss;

import io.github.azenenen.burfinal.ai.AiProfile;
import io.github.azenenen.burfinal.ai.AiState;
import io.github.azenenen.burfinal.ai.Brain;
import io.github.azenenen.burfinal.api.BossState;
import io.github.azenenen.burfinal.api.event.BossPhaseEvent;
import io.github.azenenen.burfinal.api.event.BossSkillEvent;
import io.github.azenenen.burfinal.combat.CombatMode;
import io.github.azenenen.burfinal.combat.Damage;
import io.github.azenenen.burfinal.combat.DamageTag;
import io.github.azenenen.burfinal.combat.ThreatTable;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.encounter.Encounter;
import io.github.azenenen.burfinal.entity.EntityFactory;
import io.github.azenenen.burfinal.model.ModelInstance;
import io.github.azenenen.burfinal.phase.Phase;
import io.github.azenenen.burfinal.phase.Phases;
import io.github.azenenen.burfinal.skill.Action;
import io.github.azenenen.burfinal.skill.Cast;
import io.github.azenenen.burfinal.skill.Shape;
import io.github.azenenen.burfinal.skill.SkillContext;
import io.github.azenenen.burfinal.skill.SkillDefinition;
import io.github.azenenen.burfinal.skill.Targeting;
import io.github.azenenen.burfinal.spawn.SafeSpot;
import io.github.azenenen.burfinal.ui.BossBarView;
import io.github.azenenen.burfinal.util.Chances;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.slf4j.Logger;

/**
 * One boss in the world. It keeps the definition it began with, also if the files are read again. Its real health is counted here,
 * because Minecraft cannot store as much; the entity always has the same part of its own health left.
 */
public final class Boss {

    private record Task(long at, long number, Runnable work) {}

    private record Modifier(Attribute attribute, NamespacedKey key, long until) {}

    private static final class Ready {
        private int charges;
        private long next;
    }

    private final UUID id = UUID.randomUUID();
    private final BossDefinition definition;
    private final Map<String, SkillDefinition> skills;
    private final Encounter encounter;
    private final EntityFactory factory;
    private final Logger logger;
    private final Random random;
    private final int offset;
    private final ThreatTable threat;
    private final Phases phases;
    private final Brain brain;
    private final BossBarView bar;
    private final PriorityQueue<Task> tasks = new PriorityQueue<>((one, other) -> one.at() == other.at() ? Long.compare(one.number(), other.number()) : Long.compare(one.at(), other.at()));
    private final List<Modifier> modifiers = new ArrayList<>();
    private final Map<String, Ready> ready = new HashMap<>();
    private final Map<String, Integer> happened = new HashMap<>();
    private final Map<UUID, double[]> recent = new HashMap<>();

    private BossState state = BossState.CREATED;
    private Mob entity;
    private ModelInstance model;
    private Location home;
    private double maxHealth;
    private double health;
    private long age;
    private long numbers;
    private Player target;
    private Cast cast;
    private long busyUntil;
    private long nextSkill;
    private long nextBlow;
    private long transitionEnd;
    private double shield;
    private long shieldEnd;
    private Runnable shieldBroken;
    private boolean guarded;
    private Location goal;
    private Location before;
    private int stuck;
    private Player hitter;
    private long hitAt;
    private boolean unsynced;
    private Vector steer;

    public Boss(BossDefinition definition, Map<String, SkillDefinition> skills, Encounter encounter, EntityFactory factory, Logger logger, long seed) {
        this.definition = definition;
        this.skills = skills;
        this.encounter = encounter;
        this.factory = factory;
        this.logger = logger;
        this.random = new Random(seed);
        this.offset = random.nextInt(20);
        this.threat = new ThreatTable(definition.ai().threat());
        this.phases = new Phases(definition.phases());
        this.brain = new Brain(new Mind(), definition.ai(), this::trace);
        this.bar = new BossBarView(definition);
    }

    private void trace(String text) {
        if (encounter.debug()) {
            logger.info("[debug] {} {}: {}", definition.id(), id.toString().substring(0, 8), text);
        }
    }

    // --- Life ---

    private void become(BossState next) {
        if (!state.canBecome(next)) {
            throw new IllegalStateException(definition.id() + " cannot go from " + state + " to " + next);
        }
        trace(state + " -> " + next);
        state = next;
    }

    /** Creates the entity. @return whether that was possible */
    public boolean spawn(Location place) {
        become(BossState.SPAWNING);
        home = place.clone();
        maxHealth = definition.health() * healthFactor();
        if (health <= 0) {
            health = maxHealth;
        }
        if (!create(place)) {
            become(BossState.REMOVED);
            return false;
        }
        become(BossState.ACTIVE);
        nextSkill = age + 40;
        start(phases.current(), true);
        return true;
    }

    private boolean create(Location place) {
        var created = factory.boss(definition.entity(), place, encounter.id().toString(), definition.attributes(), this::prepare);
        if (created.isEmpty()) {
            return false;
        }
        entity = created.get();
        encounter.own(entity);
        model = encounter.models().attach(this);
        if (definition.mode() != CombatMode.VANILLA_ENHANCED) {
            Bukkit.getMobGoals().removeAllGoals(entity);
            carry(definition.ai().movement());
        }
        return true;
    }

    /** Lets the entity walk, or takes over all of its movement. */
    private void carry(AiProfile.Movement movement) {
        entity.setAware(movement == AiProfile.Movement.GROUND);
        entity.setGravity(movement != AiProfile.Movement.FLYING);
        steer = null;
    }

    private void prepare(Mob mob) {
        mob.customName(definition.name());
        mob.setCustomNameVisible(definition.entity().nameShown());
        factory.set(mob, Attribute.MAX_HEALTH, Math.min(maxHealth, EntityFactory.MOST_HEALTH));
        factory.set(mob, Attribute.FOLLOW_RANGE, definition.targetRange());
        factory.set(mob, Attribute.ATTACK_DAMAGE, definition.blowDamage());
        mob.setHealth(entityHealth(mob));
    }

    /** What difficulty and players make of its health. */
    public double healthFactor() {
        return definition.scaling().healthFactor(encounter.players()) * encounter.definition().rules().difficulty().health();
    }

    private double damageFactor() {
        return definition.scaling().damageFactor(encounter.players()) * encounter.definition().rules().difficulty().damage();
    }

    private double entityHealth(LivingEntity mob) {
        var most = mob.getAttribute(Attribute.MAX_HEALTH).getValue();
        return Math.clamp(most * health / maxHealth, 0.5, most);
    }

    /** The entity is gone although nobody has won, for example because its chunk was unloaded. */
    public void lose() {
        dropModel();
        cast = null;
        tasks.clear();
        modifiers.clear();
        entity = null;
        target = null;
    }

    /** Lets a boss come back whose entity is gone. */
    public boolean comeBack() {
        if (entity != null || !state.alive()) {
            return false;
        }
        if (!create(home)) {
            return false;
        }
        apply(phases.current());
        return true;
    }

    /** @param next {@code DEFEATED} or {@code DESPAWNING} */
    public void end(BossState next) {
        if (!state.alive()) {
            return;
        }
        become(next);
        brain.defeated();
        cast = null;
        tasks.clear();
        bar.clear();
        if (next == BossState.DEFEATED) {
            animate("death");
        }
    }

    /** Removes everything that is left. Can be called in every state. */
    public void remove(boolean entityToo) {
        end(BossState.DESPAWNING);
        dropModel();
        bar.clear();
        if (entity != null && entityToo) {
            entity.remove();
        }
        entity = null;
        target = null;
        if (state != BossState.REMOVED) {
            state = BossState.REMOVED;
        }
    }

    /** Puts it into the model of the resource pack, as soon as somebody is near who can see it. */
    private void dress() {
        if (encounter.models().better(this, model)) {
            dropModel();
            model = encounter.models().attach(this);
            if (model != null) {
                model.state(phases.current().state());
            }
        }
    }

    private void dropModel() {
        if (model != null) {
            model.remove();
            model = null;
        }
    }

    /** Whether its entity is in the world right now. */
    public boolean present() {
        return entity != null && entity.isValid();
    }

    // --- Time ---

    public void later(int ticks, Runnable work) {
        if (ticks <= 0) {
            safely(work);
        } else {
            tasks.add(new Task(age + ticks, numbers++, work));
        }
    }

    private void safely(Runnable work) {
        try {
            work.run();
        } catch (RuntimeException exception) {
            logger.error("A skill of {} has failed. The fight goes on without this action.", definition.id(), exception);
        }
    }

    public void tick() {
        if (state == BossState.DEFEATED && model != null) {
            // Only its last animation is left.
            model.tick(++age, false);
        }
        if (!state.alive() || !present()) {
            return;
        }
        age++;
        while (!tasks.isEmpty() && tasks.peek().at() <= age) {
            safely(tasks.poll().work());
            if (!present() || !state.alive()) {
                return;
            }
        }
        expire();
        if (unsynced) {
            unsynced = false;
            sync();
        }
        if (state == BossState.PHASE_TRANSITION) {
            entity.setVelocity(new Vector(0, Math.min(0, entity.getVelocity().getY()), 0));
            if (age >= transitionEnd) {
                become(BossState.ENGAGED);
                brain.wake();
            }
        } else if (age % 5 == 0) {
            phases.next(new Situation()).ifPresent(phase -> start(phase, false));
        }
        if (cast != null && cast.tick()) {
            var skill = cast.skill();
            cast = null;
            happened(skill.id());
            var end = Action.length(skill.actions()) + skill.recover();
            busyUntil = age + end;
            nextSkill = Math.max(nextSkill, busyUntil + (long) (brain.profile().skillEvery() * phases.current().cooldowns()));
            animate("attack");
            brain.wake();
        }
        if (age % 20 == 0) {
            threat.decay();
            recent.clear();
            dress();
        }
        brain.tick(age, offset);
        steer();
        if (model != null) {
            model.tick(age, moving());
        }
        bar.update(encounter, this, age);
    }

    private void expire() {
        if (!modifiers.isEmpty()) {
            modifiers.removeIf(modifier -> {
                if (modifier.until() > age) {
                    return false;
                }
                var instance = entity.getAttribute(modifier.attribute());
                if (instance != null) {
                    instance.removeModifier(modifier.key());
                }
                return true;
            });
        }
        if (shield > 0 && age >= shieldEnd) {
            shield = 0;
        }
    }

    // --- Phases ---

    private final class Situation implements Phase.Situation {
        @Override
        public double health() {
            return percent();
        }

        @Override
        public double seconds() {
            return age / 20.0;
        }

        @Override
        public int players() {
            return encounter.fighters().size();
        }

        @Override
        public int defeated() {
            return encounter.addsDefeated();
        }

        @Override
        public int happened(String name) {
            return happened.getOrDefault(name, 0) + encounter.happened(name);
        }
    }

    private void start(Phase phase, boolean first) {
        if (!first) {
            cast = null;
            tasks.clear();
            busyUntil = age;
            if (phase.transition() > 0) {
                become(BossState.PHASE_TRANSITION);
                transitionEnd = age + phase.transition();
                animate("phase-transition");
            }
            nextSkill = age + phase.transition() + 20;
        }
        apply(phase);
        if (phase.resetCooldowns()) {
            ready.clear();
        }
        brain.profile(phase.ai() == null ? definition.ai() : phase.ai());
        bar.phase(phase);
        Action.run(phase.actions(), new SkillContext(this, "phase/" + phase.id(), Shape.POINT, location(), direction(), () -> List.copyOf(encounter.fighters())));
        if (!first) {
            Bukkit.getPluginManager().callEvent(new BossPhaseEvent(encounter.view(this), phase.id(), phases.number()));
        }
        brain.wake();
    }

    private void apply(Phase phase) {
        factory.set(entity, Attribute.ATTACK_DAMAGE, definition.blowDamage() * phase.damage() * damageFactor());
        var speed = definition.attributes().get(Attribute.MOVEMENT_SPEED);
        if (speed != null) {
            factory.set(entity, Attribute.MOVEMENT_SPEED, speed * phase.speed());
        }
        if (definition.mode() != CombatMode.VANILLA_ENHANCED) {
            carry((phase.ai() == null ? definition.ai() : phase.ai()).movement());
        }
        if (model != null) {
            model.state(phase.state());
        }
    }

    // --- Fighting ---

    private final class Mind implements Brain.Body {
        @Override
        public boolean transitioning() {
            return state == BossState.PHASE_TRANSITION;
        }

        @Override
        public boolean casting() {
            if (cast != null && definition.mode() != CombatMode.VANILLA_ENHANCED) {
                hold();
            }
            return cast != null;
        }

        @Override
        public boolean recovering() {
            return age < busyUntil;
        }

        @Override
        public boolean findTarget() {
            var profile = brain.profile();
            var candidates = new HashMap<UUID, Player>();
            var here = entity.getLocation();
            for (var fighter : encounter.fighters()) {
                if (fighter.getWorld().equals(here.getWorld()) && fighter.getLocation().distanceSquared(here) <= definition.targetRange() * definition.targetRange()) {
                    candidates.put(fighter.getUniqueId(), fighter);
                }
            }
            if (profile.sight()) {
                // Only if anybody can be seen. Otherwise hiding would be a way to make a boss stand still.
                var visible = new HashMap<>(candidates);
                visible.values().removeIf(player -> !entity.hasLineOfSight(player));
                candidates = visible.isEmpty() ? candidates : visible;
            }
            if (candidates.keySet().stream().allMatch(player -> threat.of(player) == 0)) {
                // Nobody has done anything yet, so the nearest one is the most interesting.
                candidates.values().stream().min(java.util.Comparator.comparingDouble(player -> player.getLocation().distanceSquared(here)))
                        .ifPresent(nearest -> threat.add(nearest.getUniqueId(), 1));
            }
            var chosen = threat.choose(candidates.keySet(), age).map(candidates::get).orElse(null);
            if (chosen != target) {
                trace("target " + (chosen == null ? "nobody" : chosen.getName()));
                target = chosen;
                stuck = 0;
                if (definition.mode() == CombatMode.VANILLA_ENHANCED) {
                    entity.setTarget(chosen);
                }
            }
            if (state == BossState.ACTIVE && chosen != null) {
                become(BossState.ENGAGED);
            } else if (state == BossState.ENGAGED && chosen == null) {
                become(BossState.ACTIVE);
            }
            return chosen != null;
        }

        @Override
        public boolean strayed() {
            var here = entity.getLocation();
            return !here.getWorld().equals(home.getWorld()) || here.distanceSquared(home) > definition.leash() * definition.leash() || !encounter.arena().near(here, 4);
        }

        @Override
        public void goHome() {
            var here = entity.getLocation();
            if (!here.getWorld().equals(home.getWorld()) || here.distanceSquared(home) > definition.leash() * definition.leash() * 1.3) {
                encounter.move(entity, home);
            } else if (here.distanceSquared(home) > 9) {
                walk(home, 1);
                unstick(home);
            } else {
                hold();
            }
        }

        @Override
        public void hold() {
            goal = null;
            steer = null;
            if (definition.mode() != CombatMode.VANILLA_ENHANCED && brain.profile().movement() == AiProfile.Movement.GROUND) {
                entity.getPathfinder().stopPathfinding();
            }
            face();
        }

        @Override
        public boolean useSkill() {
            return age >= nextSkill && choose();
        }

        @Override
        public boolean defend() {
            return age >= nextSkill && choose(skill -> skill.tags().contains("defense"));
        }

        @Override
        public boolean reposition(double chance) {
            var range = brain.profile().range();
            var distance = distance();
            var close = distance < range.least();
            if (brain.profile().movement() == AiProfile.Movement.STATIONARY || definition.mode() == CombatMode.VANILLA_ENHANCED
                    || !close && random.nextDouble() >= chance) {
                return goal != null && age % 40 != 0 && entity.getLocation().distanceSquared(goal) > 4;
            }
            // To the side, and away if somebody is too close.
            var away = entity.getLocation().toVector().subtract(target.getLocation().toVector()).setY(0);
            away = away.lengthSquared() < 0.01 ? new Vector(1, 0, 0) : away.normalize();
            away.rotateAroundY((random.nextBoolean() ? 1 : -1) * Math.toRadians(35 + random.nextInt(40)));
            var wanted = target.getLocation().add(away.multiply((range.least() + range.most()) / 2 + 1));
            var place = SafeSpot.near(wanted, definition.entity().width(), definition.entity().height(), 2, 3, brain.profile().movement() == AiProfile.Movement.GROUND,
                    encounter.arena()::contains);
            place.ifPresent(spot -> {
                goal = spot;
                walk(spot, 1.15);
            });
            return place.isPresent();
        }

        @Override
        public boolean melee() {
            if (definition.mode() == CombatMode.VANILLA_ENHANCED || definition.blowDamage() <= 0 || age < nextBlow || distance() > brain.profile().melee()
                    || !entity.hasLineOfSight(target)) {
                return false;
            }
            nextBlow = age + brain.profile().meleeEvery();
            face();
            entity.swingMainHand();
            animate("attack");
            if (definition.mode() == CombatMode.HYBRID) {
                entity.attack(target);
            } else {
                encounter.hurt(Boss.this, target, damage("blow", Set.of(DamageTag.MELEE), definition.blowDamage()), false);
            }
            return true;
        }

        @Override
        public boolean chase() {
            if (definition.mode() == CombatMode.VANILLA_ENHANCED) {
                return true;
            }
            if (brain.profile().movement() == AiProfile.Movement.STATIONARY) {
                face();
                return true;
            }
            goal = null;
            if (distance() <= brain.profile().range().most() && entity.hasLineOfSight(target)) {
                hold();
                return true;
            }
            walk(target.getLocation(), 1);
            unstick(target.getLocation());
            return true;
        }

        @Override
        public double health() {
            return percent();
        }
    }

    /** From the edge of one body to the other. */
    private double distance() {
        if (target == null || !target.getWorld().equals(entity.getWorld())) {
            return Double.MAX_VALUE;
        }
        var box = entity.getBoundingBox();
        var other = target.getBoundingBox();
        var x = Math.max(0, Math.max(box.getMinX() - other.getMaxX(), other.getMinX() - box.getMaxX()));
        var y = Math.max(0, Math.max(box.getMinY() - other.getMaxY(), other.getMinY() - box.getMaxY()));
        var z = Math.max(0, Math.max(box.getMinZ() - other.getMaxZ(), other.getMinZ() - box.getMaxZ()));
        return Math.sqrt(x * x + y * y + z * z);
    }

    private void face() {
        if (target == null) {
            return;
        }
        if (entity.isAware()) {
            entity.lookAt(target);
        } else {
            var way = target.getEyeLocation().toVector().subtract(entity.getEyeLocation().toVector());
            if (way.lengthSquared() > 0.01) {
                var look = new Location(entity.getWorld(), 0, 0, 0).setDirection(way);
                // A phantom is drawn the other way round: its front goes up when it looks down.
                entity.setRotation(look.getYaw(), entity instanceof Phantom ? Math.clamp(-look.getPitch(), -35, 35) : look.getPitch());
            }
        }
    }

    private void walk(Location to, double hurry) {
        var instance = entity.getAttribute(Attribute.MOVEMENT_SPEED);
        // Skills that change its speed count in the air as well.
        var changed = instance == null || instance.getBaseValue() <= 0 ? 1 : instance.getValue() / instance.getBaseValue();
        var speed = brain.profile().speed() * hurry * phases.current().speed() * changed;
        switch (brain.profile().movement()) {
            case GROUND -> {
                if (!entity.getPathfinder().moveTo(to, brain.profile().speed() * hurry)) {
                    stuck += 2;
                }
            }
            case FLYING -> {
                var above = to.clone().add(0, brain.profile().hover(), 0);
                var way = above.toVector().subtract(entity.getLocation().toVector());
                steer = way.lengthSquared() < 1 ? null : way.normalize().multiply(0.32 * speed);
            }
            case STATIONARY -> {
                // Stays where it is.
            }
        }
    }

    /** Bosses that fly are pushed a bit every tick, which looks smoother than a new direction at every decision. */
    private void steer() {
        if (brain.profile().movement() == AiProfile.Movement.GROUND || definition.mode() == CombatMode.VANILLA_ENHANCED) {
            return;
        }
        var wanted = steer == null ? new Vector() : steer;
        if (brain.profile().movement() == AiProfile.Movement.FLYING) {
            entity.setVelocity(entity.getVelocity().multiply(0.8).add(wanted.clone().multiply(0.25)));
            entity.setFallDistance(0);
        }
        if (target != null && age % 2 == 0 && cast == null) {
            face();
        }
    }

    /** Large bodies get stuck in ruins. After a while without progress it appears closer to where it wants to go. */
    private void unstick(Location to) {
        var here = entity.getLocation();
        stuck = before != null && before.getWorld().equals(here.getWorld()) && before.distanceSquared(here) < 0.04 ? stuck + 1 : Math.max(0, stuck - 1);
        before = here;
        if (stuck * brain.profile().decide() < 100) {
            return;
        }
        stuck = 0;
        SafeSpot.near(to.clone().add(random.nextInt(-3, 4), 0, random.nextInt(-3, 4)), definition.entity().width(), definition.entity().height(), 6, 6,
                brain.profile().movement() == AiProfile.Movement.GROUND, encounter.arena()::contains).ifPresent(place -> {
                    trace("was stuck");
                    encounter.move(entity, place);
                });
    }

    private boolean moving() {
        return entity.getVelocity().setY(0).lengthSquared() > 0.004 || entity.getPathfinder().hasPath();
    }

    private boolean choose() {
        return choose(skill -> true);
    }

    private boolean choose(java.util.function.Predicate<SkillDefinition> filter) {
        var names = phases.current().skills().isEmpty() ? definition.skills() : phases.current().skills();
        var possible = new ArrayList<SkillDefinition>();
        var distance = distance();
        for (var name : names) {
            var skill = skills.get(name);
            if (skill != null && filter.test(skill) && usable(skill, distance)) {
                possible.add(skill);
            }
        }
        var chosen = Chances.pick(possible, SkillDefinition::weight, random);
        return chosen != null && begin(chosen);
    }

    private boolean usable(SkillDefinition skill, double distance) {
        var state = ready.get(skill.id());
        if (state != null && state.charges <= 0 && age < state.next) {
            return false;
        }
        if (!skill.phases().isEmpty() && !skill.phases().contains(phases.current().id())) {
            return false;
        }
        if (!skill.condition().test(percent(), encounter.fighters().size(), encounter.adds().size())) {
            return false;
        }
        return !skill.targeting().needsPlayer() && skill.targeting() != Targeting.AREA_AROUND_BOSS
                || distance >= skill.least() && distance <= skill.most() && (!skill.sight() || target != null && entity.hasLineOfSight(target));
    }

    /** Uses a skill now. @return whether that was possible */
    public boolean begin(SkillDefinition skill) {
        if (cast != null || !state.alive() || state == BossState.PHASE_TRANSITION || !present()) {
            return false;
        }
        var aimed = aim(skill.targeting());
        if (aimed == null && skill.targeting().needsPlayer()) {
            return false;
        }
        var event = new BossSkillEvent(encounter.view(this), skill.id());
        if (!event.callEvent()) {
            nextSkill = age + 20;
            return false;
        }
        var cooldown = (long) (skill.cooldown() * phases.current().cooldowns());
        var charge = ready.computeIfAbsent(skill.id(), name -> {
            var fresh = new Ready();
            fresh.charges = skill.charges();
            return fresh;
        });
        if (charge.charges <= 0) {
            charge.charges = skill.charges();
        }
        if (--charge.charges <= 0) {
            charge.next = age + cooldown;
        }
        cast = new Cast(this, skill, aimed == null ? target : aimed, aimed == null ? List.of() : List.of(aimed));
        cast.start();
        trace("uses " + skill.id());
        return true;
    }

    private Player aim(Targeting targeting) {
        var fighters = List.copyOf(encounter.fighters());
        var here = entity.getLocation();
        java.util.Comparator<Player> nearest = java.util.Comparator.comparingDouble(player -> player.getLocation().distanceSquared(here));
        return switch (targeting) {
            case NEAREST_PLAYER -> fighters.stream().min(nearest).orElse(null);
            case FARTHEST_PLAYER -> fighters.stream().max(nearest).orElse(null);
            case HIGHEST_THREAT -> threat.highest(fighters.stream().map(Player::getUniqueId).toList()).map(Bukkit::getPlayer).orElse(null);
            case LOWEST_HEALTH_PLAYER -> fighters.stream().min(java.util.Comparator.comparingDouble(Player::getHealth)).orElse(null);
            case RANDOM_VALID_PLAYER -> fighters.isEmpty() ? null : fighters.get(random.nextInt(fighters.size()));
            default -> target;
        };
    }

    /** Damage of a skill, with everything that the boss itself adds. */
    public Damage damage(String skill, Set<DamageTag> tags, double base) {
        return new Damage(id, encounter.id(), skill, phases.current().id(), tags, base).times(Damage.Stage.ATTACKER, damageFactor())
                .times(Damage.Stage.PHASE, phases.current().damage());
    }

    // --- Being hit ---

    /**
     * What resistances, the phase and crystals leave of a hit. If BurCore is there, it applies this together with everything else
     * that belongs to the target. Otherwise BurFinal does it itself.
     *
     * @param sources the Path, weapon and enchantments that take part, by complete ID
     */
    public double factor(Set<DamageTag> tags, Set<String> sources) {
        return definition.rules().factor(tags) * definition.rules().factorOf(sources) * phases.current().defense() * (guarded ? 0.1 : 1);
    }

    /** @param player who has done it, or {@code null} */
    public double cap(double left, UUID player) {
        var done = player == null ? 0 : recent.computeIfAbsent(player, one -> new double[1])[0];
        return definition.rules().cap(left, done);
    }

    /** Whether nothing can hurt it at the moment. */
    public boolean invulnerable() {
        return state == BossState.PHASE_TRANSITION && definition.rules().invulnerableInTransition() || !state.alive();
    }

    /** What the shield does not hold back. Uses it up. */
    public double throughShield(double damage) {
        if (shield <= 0) {
            return damage;
        }
        var held = Math.min(shield, damage);
        shield -= held;
        if (shield <= 0 && shieldBroken != null) {
            var broken = shieldBroken;
            shieldBroken = null;
            later(1, broken);
        }
        return damage - held;
    }

    /** Takes health away. @return whether nothing is left */
    public boolean hurt(double amount, Player by) {
        health = Math.max(0, health - amount);
        unsynced = true;
        if (by != null) {
            hitter = by;
            hitAt = age;
            threat.add(by.getUniqueId(), amount);
            recent.computeIfAbsent(by.getUniqueId(), one -> new double[1])[0] += amount;
        }
        if (cast != null && cast.hurt(amount)) {
            var stopped = cast;
            cast = null;
            stopped.cancel();
            busyUntil = age + 40;
            nextSkill = age + 60;
            encounter.interrupted(this, by);
        }
        if (model != null) {
            model.hurt();
        }
        if (state == BossState.ACTIVE) {
            brain.wake();
        }
        return health <= 0;
    }

    /** Whoever has hurt it last, if that was within the last ten seconds. Fire and poison count for them. */
    public Player lastHitter() {
        return hitter != null && age - hitAt < 200 && encounter.fights(hitter) ? hitter : null;
    }

    /** Nobody is there. It forgets everybody and waits. */
    public void rest() {
        threat.clear();
        target = null;
        steer = null;
        cast = null;
        tasks.clear();
        bar.clear();
    }

    /** Gives the entity the health that the boss has. */
    public void sync() {
        if (present() && !entity.isDead() && health > 0) {
            entity.setHealth(entityHealth(entity));
        }
    }

    public void heal(double amount) {
        if (state.alive() && Double.isFinite(amount) && amount > 0) {
            health = Math.min(maxHealth, health + amount);
            sync();
        }
    }

    /** More players mean more health. The part that is left stays the same. */
    public void rescale() {
        var next = definition.health() * healthFactor();
        if (next > maxHealth) {
            health *= next / maxHealth;
            maxHealth = next;
            if (present()) {
                factory.set(entity, Attribute.MAX_HEALTH, Math.min(maxHealth, EntityFactory.MOST_HEALTH));
                sync();
                factory.set(entity, Attribute.ATTACK_DAMAGE, definition.blowDamage() * phases.current().damage() * damageFactor());
            }
        }
    }

    public void shield(double amount, int ticks, Runnable broken) {
        shield = Math.max(shield, amount);
        shieldEnd = age + ticks;
        shieldBroken = broken;
    }

    /** While crystals protect it, almost nothing gets through. */
    public void guarded(boolean guarded) {
        this.guarded = guarded;
    }

    public boolean guarded() {
        return guarded;
    }

    public void modify(Attribute attribute, AttributeModifier.Operation operation, double value, int ticks) {
        var instance = entity.getAttribute(attribute);
        if (instance != null) {
            var key = new NamespacedKey(Node.NAMESPACE, "skill/" + numbers++);
            instance.addTransientModifier(new AttributeModifier(key, value, operation));
            modifiers.add(new Modifier(attribute, key, age + ticks));
        }
    }

    public void animate(String name) {
        if (model != null) {
            model.play(name);
        }
    }

    public void happened(String name) {
        happened.merge(name, 1, Integer::sum);
    }

    /** Something has changed that the boss should react to at once. */
    public void wake() {
        brain.wake();
    }

    // --- What others can see ---

    public UUID id() {
        return id;
    }

    public BossDefinition definition() {
        return definition;
    }

    public Encounter encounter() {
        return encounter;
    }

    public BossState state() {
        return state;
    }

    public AiState thinking() {
        return brain.state();
    }

    /** Only while {@link #present()}. */
    public Mob entity() {
        return entity;
    }

    public Location location() {
        return entity == null ? home.clone() : entity.getLocation();
    }

    /** From where it shoots. */
    public Location eye() {
        return entity.getEyeLocation();
    }

    private Vector direction() {
        var way = location().getDirection().setY(0);
        return way.lengthSquared() < 1e-6 ? new Vector(0, 0, 1) : way.normalize();
    }

    public Location home() {
        return home;
    }

    /** Whom it fights at the moment, or {@code null}. */
    public Player target() {
        return target != null && encounter.fights(target) ? target : null;
    }

    public ThreatTable threat() {
        return threat;
    }

    public long age() {
        return age;
    }

    public double health() {
        return health;
    }

    public double maxHealth() {
        return maxHealth;
    }

    public double shieldLeft() {
        return shield;
    }

    /** What is left of its health, from 0 to 100. */
    public double percent() {
        return maxHealth <= 0 ? 0 : 100 * health / maxHealth;
    }

    public Phases phases() {
        return phases;
    }

    public SkillDefinition casting() {
        return cast == null ? null : cast.skill();
    }

    public Map<String, SkillDefinition> skills() {
        return skills;
    }
}
