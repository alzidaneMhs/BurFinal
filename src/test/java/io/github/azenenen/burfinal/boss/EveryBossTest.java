package io.github.azenenen.burfinal.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.api.event.BossPhaseEvent;
import io.github.azenenen.burfinal.api.event.BossSkillEvent;
import io.github.azenenen.burfinal.api.event.EncounterEndEvent;
import io.github.azenenen.burfinal.sim.Lenient;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Fights against every boss, from the beginning to the reward. */
class EveryBossTest {

    /** Writes down what happens in a fight. */
    public static final class Watch implements Listener {
        final LinkedHashSet<String> phases = new LinkedHashSet<>();
        final TreeMap<String, Integer> skills = new TreeMap<>();
        final List<String> ends = new ArrayList<>();
        double hurt;
        double worst;

        @EventHandler
        public void onPhase(BossPhaseEvent event) {
            phases.add(event.phase());
        }

        @EventHandler
        public void onSkill(BossSkillEvent event) {
            skills.merge(event.skill(), 1, Integer::sum);
        }

        @EventHandler
        public void onEnd(EncounterEndEvent event) {
            ends.add(event.encounter().state().toString());
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onHurt(EntityDamageEvent event) {
            if (event.getEntity() instanceof PlayerMock) {
                hurt += event.getFinalDamage();
                worst = Math.max(worst, event.getFinalDamage());
            }
        }
    }

    private static final double[] DISTANCES = {3, 6, 10, 15, 4, 8, 20};

    @Test
    void canBeDefeated() throws Exception {
        var report = new StringBuilder();
        var mistakes = new ArrayList<String>();
        try (var game = new Game()) {
            var players = List.of(game.player("Ayu", 6, 0), game.player("Budi", -5, 4));
            for (var player : players) {
                // They are here to see everything, not to win.
                player.getAttribute(Attribute.MAX_HEALTH).setBaseValue(1000);
            }
            var repeated = new HashMap<String, TreeSet<String>>();
            var extra = new HashMap<String, Integer>();
            var open = new ArrayDeque<>(game.api().bosses());
            while (!open.isEmpty()) {
                var boss = open.poll();
                var watch = new Watch();
                game.server.getPluginManager().registerEvents(watch, game.plugin);
                players.forEach(player -> {
                    player.getInventory().clear();
                    player.setTotalExperience(0);
                });
                players.get(0).teleport(game.ground(6, 0));
                players.get(1).teleport(game.ground(-5, 4));
                game.api().spawnBoss(boss.id(), game.ground(0, 0));
                int ticks = 0;
                while (watch.ends.isEmpty() && ticks < 20_000) {
                    game.run(1);
                    ticks++;
                    for (var player : players) {
                        player.setHealth(1000);
                        player.setNoDamageTicks(0);
                    }
                    if (ticks % 80 == 0) {
                        // Near, further away, far and near again, around the boss.
                        var middle = game.api().activeBosses().stream().findFirst().map(one -> one.location()).orElse(game.ground(0, 0));
                        for (int i = 0; i < players.size(); i++) {
                            var distance = DISTANCES[(ticks / 80 + i) % DISTANCES.length];
                            var angle = ticks / 80 * 0.7 + i * 2;
                            var at = game.ground(middle.getX() + Math.cos(angle) * distance, middle.getZ() + Math.sin(angle) * distance);
                            players.get(i).teleport(at.setDirection(middle.toVector().subtract(at.toVector()).setY(0)));
                        }
                    }
                    if (ticks > 200 && ticks % 12 == 0) {
                        var hitter = players.get(ticks / 12 % 2);
                        game.api().activeBosses().stream().findFirst().flatMap(one -> java.util.Optional.ofNullable(game.server.getEntity(one.entity()))).ifPresent(entity -> {
                            ((LivingEntity) entity).setNoDamageTicks(0);
                            ((LivingEntity) entity).damage(boss.health() / 300, hitter);
                        });
                    }
                }
                game.run(100);
                game.until(() -> players.stream().noneMatch(player -> player.getInventory().isEmpty()));
                var name = boss.id();
                if (!watch.ends.equals(List.of("COMPLETED"))) {
                    mistakes.add(name + " ended with " + watch.ends + " after " + ticks + " ticks");
                }
                if (watch.phases.size() != boss.phases().size() - 1) {
                    mistakes.add(name + " only had the phases " + watch.phases + " of " + boss.phases());
                }
                // Skills are chosen by chance, so a rare one may need another fight.
                var unused = repeated.computeIfAbsent(name, id -> new TreeSet<>(boss.skills()));
                unused.removeAll(watch.skills.keySet());
                if (!unused.isEmpty()) {
                    if (extra.merge(name, 1, Integer::sum) > 4) {
                        mistakes.add(name + " never used " + unused);
                    } else {
                        open.add(boss);
                    }
                }
                if (watch.hurt <= 0) {
                    mistakes.add(name + " never hurt anybody");
                }
                if (players.stream().anyMatch(player -> player.getInventory().isEmpty())) {
                    mistakes.add(name + " gave no reward");
                }
                var left = game.world.getEntities().stream().filter(entity -> !(entity instanceof PlayerMock) && !(entity instanceof org.bukkit.entity.Item)).map(entity -> entity.getType().name()).toList();
                if (!left.isEmpty()) {
                    mistakes.add(name + " left " + left);
                }
                if (!game.complaints().isEmpty()) {
                    mistakes.add(name + ": " + game.complaints().getFirst());
                    break;
                }
                report.append("%-40s %5d ticks, %4.0f damage, at most %4.1f, %s%n".formatted(name, ticks, watch.hurt, watch.worst, watch.skills.entrySet().stream()
                        .map(entry -> entry.getKey().substring(entry.getKey().indexOf('/') + 1) + " " + entry.getValue()).toList()));
                org.bukkit.event.HandlerList.unregisterAll(watch);
            }
        }
        System.out.println(report);
        System.out.println("Not simulated: " + new TreeSet<>(Lenient.SKIPPED));
        assertEquals("", String.join("\n", mistakes));
        assertTrue(report.length() > 0);
    }
}
