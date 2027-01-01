package io.github.azenenen.burfinal.benchmark;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.api.ApiException;
import io.github.azenenen.burfinal.api.event.BossSkillEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * How long BurFinal itself needs for a tick. Run it with {@code gradlew benchmark}; it does not belong to the normal tests.
 *
 * <p>The server is simulated. What Minecraft does with the creatures, their paths, the particles and the network is therefore not
 * measured, and the simulation costs time that a real server does not need. The numbers show how the work grows with the number of
 * fights. They do not say how many TPS a server has.
 */
@Tag("benchmark")
class LoadBenchmark {

    /** Shows that the bosses really fight while the time is taken. */
    public static final class Counter implements Listener {

        private int skills;
        private int hits;

        @EventHandler
        public void onSkill(BossSkillEvent event) {
            skills++;
        }

        @EventHandler
        public void onDamage(EntityDamageEvent event) {
            if (event.getEntity() instanceof PlayerMock) {
                hits++;
            }
        }
    }

    private static final int WARM_UP = 1_200;
    private static final int MEASURED = 2_400;

    /**
     * @param cooldowns a part of the normal cooldown, so that bosses use more skills at once
     * @param pack      whether everybody has the resource pack, so that bosses are put together from many parts
     */
    private static void measure(String name, List<String> bosses, int playersPerBoss, double cooldowns, boolean pack) throws IOException {
        try (var game = new Game(folder -> {
            if (pack) {
                everybodyHasThePack(folder);
            }
            if (cooldowns != 1) {
                faster(folder, cooldowns);
            }
        })) {
            game.world.loaded = 80;
            var groups = new ArrayList<List<PlayerMock>>();
            var places = new HashMap<PlayerMock, Location>();
            for (int i = 0; i < bosses.size(); i++) {
                var group = new ArrayList<PlayerMock>();
                var middle = game.ground(i % 5 * 200, i / 5 * 200);
                for (int j = 0; j < playersPerBoss; j++) {
                    var angle = j * 2.4;
                    var player = game.player("P" + i + "x" + j, middle.getX() + Math.cos(angle) * (4 + j % 8), middle.getZ() + Math.sin(angle) * (4 + j % 8));
                    player.getAttribute(Attribute.MAX_HEALTH).setBaseValue(1_000);
                    group.add(player);
                    places.put(player, player.getLocation());
                }
                groups.add(group);
                game.api().spawnBoss(bosses.get(i), middle);
            }
            assertEquals(bosses.size(), game.api().activeEncounters().size());
            var times = new long[MEASURED];
            var counter = new Counter();
            game.server.getPluginManager().registerEvents(counter, game.plugin);
            for (int tick = 0; tick < WARM_UP + MEASURED; tick++) {
                if (tick == WARM_UP) {
                    for (var boss : game.api().activeBosses()) {
                        assertTrue(boss.health() < boss.maxHealth() * 0.2, () -> boss.definition() + " is not in its last phase: " + boss.health() + " of " + boss.maxHealth());
                    }
                    counter.skills = 0;
                    counter.hits = 0;
                }
                long began = System.nanoTime();
                game.server.getScheduler().performOneTick();
                if (tick >= WARM_UP) {
                    times[tick - WARM_UP] = System.nanoTime() - began;
                }
                game.world.move();
                for (var group : groups) {
                    for (var player : group) {
                        player.setHealth(1_000);
                        player.setNoDamageTicks(0);
                    }
                }
                if (tick % 20 == 0) {
                    // Creatures cannot walk here. So whoever was thrown away comes back, or the boss would soon have nobody in reach.
                    places.forEach(PlayerMock::teleport);
                }
                if (tick % 10 == 0) {
                    // Everybody hits, but nobody may win before the end.
                    var active = List.copyOf(game.api().activeBosses());
                    for (var boss : active) {
                        if (boss.entity() != null && game.server.getEntity(boss.entity()) instanceof LivingEntity entity && !entity.isDead()) {
                            var group = groups.stream().filter(one -> one.getFirst().getLocation().distanceSquared(entity.getLocation()) < 90 * 90).findFirst();
                            // They go through their phases before the measurement, and stay in the last one.
                            var strong = boss.health() > boss.maxHealth() * 0.15;
                            for (var player : group.orElse(new ArrayList<>())) {
                                entity.setNoDamageTicks(0);
                                entity.damage(strong ? boss.maxHealth() * 0.1 / group.get().size() : 0.01, player);
                            }
                        }
                    }
                }
            }
            var running = game.api().activeEncounters().size();
            Arrays.sort(times);
            var line = String.format(Locale.ROOT, "| %s | %d | %d | %d | %d | %.2f | %.2f | %.2f | %.2f |", name, bosses.size(), bosses.size() * playersPerBoss, counter.skills, counter.hits,
                    Arrays.stream(times).average().orElseThrow() / 1e6, times[MEASURED / 2] / 1e6, times[MEASURED * 95 / 100] / 1e6, times[MEASURED - 1] / 1e6);
            Files.writeString(Path.of("build/benchmark.md"), line + (running == bosses.size() ? "" : " only " + running + " left") + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            assertEquals(bosses.size(), running);
            assertTrue(counter.skills >= bosses.size() * 5, "The bosses did not fight");
        } catch (ApiException exception) {
            throw new AssertionError(name, exception);
        }
    }

    private static void everybodyHasThePack(Path folder) {
        try {
            Files.writeString(folder.resolve("resourcepacks/packs.yml"), "burfinal:visuals: {policy: EXTERNAL, version: 2}\n");
        } catch (IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    private static void faster(Path folder, double part) {
        try (var files = Files.walk(folder.resolve("bosses"))) {
            for (var file : files.filter(Files::isRegularFile).toList()) {
                var text = Files.readString(file).replaceAll(", skill-interval: \\w+", "");
                Files.writeString(file, text.replaceAll("ai: \\{profile: (\\w+)", "ai: {skill-interval: 10t, profile: $1").replaceAll("cooldown-multiplier: [0-9.]+", "cooldown-multiplier: " + part));
            }
        } catch (IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    @Test
    void oneBossAndASmallParty() throws IOException {
        measure("Satu boss, party kecil", List.of("burfinal:null_herald"), 4, 1, false);
    }

    @Test
    void severalMiniBosses() throws IOException {
        measure("Delapan mini boss bersamaan", List.of("burfinal:null_herald", "burfinal:pale_huntress", "burfinal:ancient_treant", "burfinal:shardwing", "burfinal:void_stalker",
                "burfinal:null_herald", "burfinal:pale_huntress", "burfinal:ancient_treant"), 3, 1, false);
    }

    @Test
    void oneRaid() throws IOException {
        measure("Satu raid boss, grup besar", List.of("burfinal:winter_sovereign"), 40, 1, false);
    }

    @Test
    void worldBossesFarApart() throws IOException {
        measure("Tiga world boss di tempat berbeda", List.of("burfinal:astral_regent", "burfinal:first_flame", "burfinal:outer_dark"), 15, 1, false);
    }

    @Test
    void manySkillsAtOnce() throws IOException {
        measure("Sepuluh boss, skill dipercepat", List.of("burfinal:winter_sovereign", "burfinal:astral_warden", "burfinal:prism_golem", "burfinal:null_herald", "burfinal:glass_pharaoh",
                "burfinal:magma_tyrant", "burfinal:astral_regent", "burfinal:first_flame", "burfinal:outer_dark", "burfinal:hollow_sovereign"), 6, 0.3, false);
    }

    @Test
    void manySkillsAtOnceWithThePack() throws IOException {
        measure("Sama, semua pemain memakai resource pack", List.of("burfinal:winter_sovereign", "burfinal:astral_warden", "burfinal:prism_golem", "burfinal:null_herald", "burfinal:glass_pharaoh",
                "burfinal:magma_tyrant", "burfinal:astral_regent", "burfinal:first_flame", "burfinal:outer_dark", "burfinal:hollow_sovereign"), 6, 0.3, true);
    }
}
