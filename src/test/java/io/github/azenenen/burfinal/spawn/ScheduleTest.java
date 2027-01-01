package io.github.azenenen.burfinal.spawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Problem;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScheduleTest {

    private static final ZoneId JAKARTA = ZoneId.of("Asia/Jakarta");

    private static List<Problem> problems(String text) throws InvalidConfigurationException {
        var problems = new ArrayList<Problem>();
        read(text, problems);
        return problems;
    }

    private static ScheduleDefinition read(String text, List<Problem> problems) throws InvalidConfigurationException {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("id: burfinal:test\nname: Test\nencounter: burfinal:null_herald\n" + text);
        return ScheduleDefinition.read(new Node(yaml, "test.yml", "", problems));
    }

    private static long at(String time) {
        return LocalDateTime.parse(time).atZone(JAKARTA).toInstant().toEpochMilli();
    }

    @Test
    void timesOfTheDay() throws InvalidConfigurationException {
        var evening = read("times: [\"20:00\", \"08:30\"]\ndays: [saturday, sunday]\n", new ArrayList<>());
        // 2026-12-30 is a Wednesday.
        assertEquals(at("2027-01-02T08:30"), evening.next(0, at("2026-12-30T21:00"), JAKARTA));
        assertEquals(at("2027-01-02T20:00"), evening.next(0, at("2027-01-02T08:30"), JAKARTA));
        assertEquals(at("2027-01-03T08:30"), evening.next(0, at("2027-01-02T20:00"), JAKARTA));
        assertEquals(at("2027-01-09T08:30"), evening.next(0, at("2027-01-03T20:00"), JAKARTA));
    }

    @Test
    void mistakesInTheFileAreFound() throws InvalidConfigurationException {
        assertEquals(List.of(), problems("every: 1h\n"));
        for (var wrong : List.of("every: 5s\n", "times: [\"25:00\"]\n", "every: 1h\ndays: [someday]\n", "every: 1h\ntrigger: WORLD_REGION\n", "every: 1h\nplace: {point: [0, 0, 0]}\n",
                "every: 1h\ntypo: 1\n")) {
            assertFalse(problems(wrong).isEmpty(), wrong);
        }
    }

    private static void write(Path folder, String text) {
        try {
            Files.writeString(folder.resolve("spawns/test.yml"), "id: burfinal:test\nname: Test\nencounter: burfinal:null_herald\n" + text);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static String problem(Game game) {
        return game.<Schedules>part("schedules").status().stream().filter(one -> one.definition().id().equals("burfinal:test")).findFirst().orElseThrow().failure();
    }

    private static void due(Game game) throws ReflectiveOperationException {
        Map<String, ?> plans = game.part("schedules", "plans");
        var plan = plans.get("burfinal:test");
        var next = plan.getClass().getDeclaredField("next");
        next.setAccessible(true);
        next.setLong(plan, 0);
    }

    @Test
    void aBossAppearsWhenItIsTime(@TempDir Path kept) throws Exception {
        try (var game = new Game(folder -> write(folder, "every: 10h\nretry-after: 5s\nplace: {world: test:arena, distance-to-player: \"10-20\"}\n"))) {
            assertTrue(game.until(() -> !game.<Map<String, ?>>part("schedules", "plans").isEmpty()));
            due(game);
            game.run(40);
            assertEquals(0, game.api().activeBosses().size(), "nobody is there");
            var ayu = game.player("Ayu", 0, 0);
            ayu.setGameMode(GameMode.SURVIVAL);
            due(game);
            game.run(40);
            assertEquals(1, game.api().activeBosses().size(), problem(game));
            game.run(100);
            assertEquals(1, game.api().activeBosses().size(), "only one");
            game.stop();
            game.keep(kept);
        }
        // After a restart it is remembered.
        try (var game = Game.again(kept)) {
            assertTrue(game.until(() -> !game.<Map<String, ?>>part("schedules", "plans").isEmpty()));
            Map<String, Object> plans = game.part("schedules", "plans");
            var plan = plans.get("burfinal:test");
            var next = plan.getClass().getDeclaredField("next");
            next.setAccessible(true);
            var hours = (next.getLong(plan) - System.currentTimeMillis()) / 3_600_000.0;
            assertTrue(hours > 9.9 && hours <= 10, "in " + hours + " hours");
        }
    }

    @Test
    void anAreaWaitsForSomebody() throws Exception {
        try (var game = new Game(folder -> write(folder, """
                trigger: WORLD_REGION
                every: 1h
                place: {world: test:arena, from: [50, 0, 50], to: [100, 300, 100], presence: 5s, distance-to-player: "10-20"}
                """))) {
            var ayu = game.player("Ayu", 0, 0);
            ayu.setGameMode(GameMode.SURVIVAL);
            assertTrue(game.until(() -> !game.<Map<String, ?>>part("schedules", "plans").isEmpty()));
            game.run(200);
            assertEquals(0, game.api().activeBosses().size());
            ayu.teleport(game.ground(70, 70));
            game.run(60);
            assertEquals(0, game.api().activeBosses().size(), "too short");
            game.run(100);
            assertEquals(1, game.api().activeBosses().size(), problem(game));
        }
    }
}
