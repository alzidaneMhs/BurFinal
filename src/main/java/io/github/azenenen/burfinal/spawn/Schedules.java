package io.github.azenenen.burfinal.spawn;

import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.encounter.EncounterDefinition;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.storage.Database;
import io.github.azenenen.burfinal.util.Text;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.slf4j.Logger;

/** Lets bosses appear by themselves, as the files in {@code spawns/} say. */
public final class Schedules {

    private static final class Plan {
        private long next;
        private long last;
        private int tries;
        private int present;
        private String failure = "";
        /** The warnings that were already given for the next time. */
        private int warned;
    }

    /** What the command shows. */
    public record Status(ScheduleDefinition definition, long next, String failure) {}

    private final Supplier<Content> content;
    private final Encounters encounters;
    private final Database database;
    private final Executor mainThread;
    private final Logger logger;
    private final Random random = new Random();
    private final Map<String, Plan> plans = new HashMap<>();
    private Map<String, Long> lastRuns;

    public Schedules(Supplier<Content> content, Encounters encounters, Database database, Executor mainThread, Logger logger) {
        this.content = content;
        this.encounters = encounters;
        this.database = database;
        this.mainThread = mainThread;
        this.logger = logger;
    }

    /** Reads when everything has happened the last time. Nothing appears before that is known. */
    public void load() {
        database.submit(sql -> {
            var all = new HashMap<String, Long>();
            sql.all("SELECT id, last_run FROM schedules", row -> all.put(row.getString(1), row.getLong(2)));
            return all;
        }).thenAcceptAsync(all -> lastRuns = all, mainThread).exceptionally(failure -> {
            logger.error("The times of scheduled bosses could not be read, so none will appear by themselves.", failure);
            return null;
        });
    }

    /** Forgets what was planned, because the files were read again. */
    public void reload() {
        plans.clear();
    }

    /** Call this once a second. */
    public void second() {
        if (lastRuns == null || !content.get().settings().schedules()) {
            return;
        }
        var now = System.currentTimeMillis();
        for (var definition : content.get().schedules().values()) {
            if (!definition.enabled()) {
                continue;
            }
            var plan = plans.computeIfAbsent(definition.id(), id -> {
                var fresh = new Plan();
                fresh.last = lastRuns.getOrDefault(id, 0L);
                if (fresh.last == 0 && definition.times().isEmpty() && definition.mode() == ScheduleDefinition.Mode.WORLD_EVENT) {
                    // Counts from now on. Otherwise a server that restarts every night would never see a boss of every second day.
                    fresh.last = now;
                    remember(id, now);
                }
                fresh.next = definition.mode() == ScheduleDefinition.Mode.WORLD_REGION ? fresh.last + definition.every()
                        : definition.next(fresh.last, now, content.get().settings().timeZone());
                return fresh;
            });
            if (definition.mode() == ScheduleDefinition.Mode.WORLD_REGION) {
                region(definition, plan, now);
            } else {
                warn(definition, plan, now);
                if (now >= plan.next) {
                    attempt(definition, plan, now, null);
                }
            }
        }
    }

    private void warn(ScheduleDefinition definition, Plan plan, long now) {
        var warnings = definition.warnings();
        while (plan.warned < warnings.size() && plan.next - now <= warnings.get(plan.warned)) {
            // After a restart only the last of those that are over is still of interest.
            var last = plan.warned + 1 == warnings.size() || plan.next - now > warnings.get(plan.warned + 1);
            if (last && plan.next > now) {
                Bukkit.getOnlinePlayers().forEach(player -> content.get().messages().send(player, "schedule.soon", "event", definition.name(), "time",
                        Text.duration(plan.next - now)));
            }
            plan.warned++;
        }
    }

    private void region(ScheduleDefinition definition, Plan plan, long now) {
        var world = Bukkit.getWorld(definition.place().world());
        Player somebody = null;
        if (world != null && now >= plan.next) {
            for (var player : world.getPlayers()) {
                var at = player.getLocation();
                if (counts(player) && definition.place().contains(at.getX(), at.getY(), at.getZ())) {
                    somebody = player;
                    break;
                }
            }
        }
        plan.present = somebody == null ? 0 : plan.present + 20;
        if (plan.present > definition.place().presence()) {
            plan.present = 0;
            attempt(definition, plan, now, somebody);
        }
    }

    private static boolean counts(Player player) {
        return player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE;
    }

    private void attempt(ScheduleDefinition definition, Plan plan, long now, Player around) {
        var problem = appear(definition, around);
        if (problem.isEmpty()) {
            plan.last = now;
            plan.failure = "";
            remember(definition.id(), now);
            Bukkit.getOnlinePlayers().forEach(player -> content.get().messages().send(player, "schedule.now", "event", definition.name()));
        } else {
            plan.failure = problem.get();
            if (plan.tries++ < definition.retries()) {
                plan.next = now + definition.retryAfter();
                encountersTrace(definition, problem.get());
                return;
            }
            logger.warn("The scheduled boss {} did not appear after {} tries: {}.", definition.id(), plan.tries, problem.get());
        }
        plan.tries = 0;
        plan.warned = 0;
        plan.next = definition.mode() == ScheduleDefinition.Mode.WORLD_REGION ? now + definition.every() : definition.next(now, now, content.get().settings().timeZone());
    }

    private void encountersTrace(ScheduleDefinition definition, String problem) {
        if (encounters.debug()) {
            logger.info("[debug] {} is tried again later: {}", definition.id(), problem);
        }
    }

    /** @return why it was not possible, or nothing if the boss is there */
    private Optional<String> appear(ScheduleDefinition definition, Player around) {
        if (Bukkit.getOnlinePlayers().size() < definition.leastOnline()) {
            return Optional.of("not enough players are online");
        }
        var now = content.get();
        var encounter = now.encounters().get(definition.encounter());
        if (encounter == null) {
            encounter = EncounterDefinition.simple(definition.encounter(), EncounterDefinition.Trigger.WORLD_EVENT, null);
        }
        var fixed = encounters.fixedPlace(encounter);
        Location place;
        if (fixed.isPresent()) {
            place = fixed.get();
        } else {
            var world = definition.place().world() == null ? null : Bukkit.getWorld(definition.place().world());
            if (world == null) {
                return Optional.of("its world is not loaded");
            }
            var point = definition.place().point();
            if (point != null) {
                place = new Location(world, point[0], point[1], point[2]);
            } else {
                var candidates = around != null ? List.of(around) : world.getPlayers().stream().filter(Schedules::counts).toList();
                if (candidates.isEmpty()) {
                    return Optional.of("nobody is in its world");
                }
                place = near(candidates.get(random.nextInt(candidates.size())), definition.place().distance().least(), definition.place().distance().most()).orElse(null);
                if (place == null) {
                    return Optional.of("there is no safe place near players");
                }
            }
        }
        var start = encounters.start(encounter, place, null);
        return start.started() ? Optional.empty() : Optional.of(Text.plain(start.problem()));
    }

    /** A safe place in the open, not too close to a player. Only looks at chunks that are loaded anyway. */
    public Optional<Location> near(Player player, double least, double most) {
        for (int i = 0; i < 12; i++) {
            var angle = random.nextDouble(Math.TAU);
            var distance = least + random.nextDouble() * Math.max(0, most - least);
            var at = player.getLocation().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
            if (!at.isChunkLoaded()) {
                continue;
            }
            var ground = at.getWorld().getHighestBlockYAt(at.getBlockX(), at.getBlockZ(), HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
            // Somebody in a cave gets it in the cave.
            var wanted = at.clone();
            if (player.getY() >= ground - 24) {
                wanted.setY(ground);
            }
            var found = SafeSpot.near(wanted, 1.6, 3, 3, 8, true, place -> place.distanceSquared(player.getLocation()) >= least * least * 0.6);
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    private void remember(String id, long now) {
        lastRuns.put(id, now);
        database.submit(sql -> sql.run("INSERT INTO schedules (id, last_run) VALUES (?, ?) ON CONFLICT (id) DO UPDATE SET last_run = excluded.last_run", id, now))
                .exceptionally(failure -> {
                    logger.error("The time of {} could not be saved.", id, failure);
                    return null;
                });
    }

    public List<Status> status() {
        return content.get().schedules().values().stream().filter(ScheduleDefinition::enabled).map(definition -> {
            var plan = plans.get(definition.id());
            return new Status(definition, plan == null ? 0 : plan.next, plan == null ? "" : plan.failure);
        }).toList();
    }
}
