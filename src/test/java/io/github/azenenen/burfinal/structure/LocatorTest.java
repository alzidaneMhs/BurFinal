package io.github.azenenen.burfinal.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.sim.Arena;
import io.github.azenenen.burfinal.sim.Lenient;
import io.github.azenenen.burfinal.worldgen.EmbeddedPack;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Searching must be right, and the server must never have to wait for it. */
class LocatorTest {

    private static final String TEMPLE = "burfinal:null_temple";

    private final Game game = new Game();
    private final Arena world = game.arena("burfinal:overworld");
    private final Grid grid = new Grid(new EmbeddedPack()::read);
    private final Blueprint temple = Blueprints.load().get(TEMPLE);
    private final String biome = grid.rule("overworld").orElseThrow().choices().stream().filter(choice -> choice.structure().equals(TEMPLE)).findFirst().orElseThrow().biomes().iterator().next();

    LocatorTest() throws IOException {
        world.biome = NamespacedKey.fromString(biome);
    }

    @AfterEach
    void close() {
        var complaints = game.complaints();
        var skipped = Lenient.SKIPPED.stream().filter(call -> call.contains("locate") || call.contains("getHighestBlock")).toList();
        game.close();
        assertEquals(List.of(), complaints);
        assertEquals(List.of(), skipped, "the server has to wait for this");
    }

    /** A world in which something begins in the chunk in the middle. */
    private void seed(Predicate<List<String>> drawn) {
        var rule = grid.rule("overworld").orElseThrow();
        var middle = new Grid.Start(0, 0);
        for (long seed = 0; ; seed++) {
            if (rule.start(seed, 0, 0).equals(middle) && drawn.test(Grid.drawn(rule, seed, middle, biome))) {
                world.seed = seed;
                return;
            }
        }
    }

    private Optional<Location> search(int x, int z, int radius) {
        var answer = new AtomicReference<Optional<Location>>();
        game.<Locator>part("locator").structure(new Location(world, x, 80, z), temple, radius, answer::set);
        assertTrue(game.until(() -> answer.get() != null));
        return answer.get();
    }

    @Test
    void theMiddleOfTheClosestBuildingIsFound() {
        seed(drawn -> drawn.getFirst().equals(TEMPLE));
        Buildings.generate(world, temple, Turn.RIGHT);
        var site = game.<Sites>part("encounters", "sites").in(world.getChunkAt(0, 0)).getFirst();
        assertEquals(site.center(world), search(500, -300, 2_000).orElseThrow());
        assertEquals(site.center(world), search(3, 3, 100).orElseThrow());
    }

    /** The ground was not good enough for what comes first, so Minecraft has taken the next one. */
    @Test
    void aBuildingInThePlaceOfAnotherOneIsFound() {
        seed(drawn -> drawn.indexOf(TEMPLE) == 1);
        Buildings.generate(world, temple, Turn.NONE);
        assertTrue(search(500, -300, 2_000).isPresent());
    }

    @Test
    void theSearchEndsIfThereIsNothing() {
        seed(drawn -> drawn.getFirst().equals(TEMPLE));
        assertTrue(search(500, -300, 100).isEmpty(), "too far away");
        world.biome = NamespacedKey.minecraft("plains");
        assertTrue(search(500, -300, 5_000).isEmpty(), "wrong biome");
        assertFalse(game.<Locator>part("locator").busy());
    }

    /** As long as the chunk in which a building begins is not loaded, nobody may ask about its other chunks. */
    @Test
    void chunksNextToAnUnknownBuildingAreNotAskedYet() {
        seed(drawn -> drawn.getFirst().equals(TEMPLE));
        Buildings.generate(world, temple, Turn.RIGHT);
        var sites = game.<Sites>part("encounters", "sites");
        world.loaded = -1;
        assertTrue(sites.near(world.getChunkAt(1, 0)).isEmpty());
        world.loaded = 16;
        assertEquals(TEMPLE, sites.near(world.getChunkAt(1, 0)).orElseThrow().getFirst().blueprint().id());
    }
}
