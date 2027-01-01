package io.github.azenenen.burfinal.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.api.event.StructureDiscoverEvent;
import io.github.azenenen.burfinal.sim.Arena;
import io.github.azenenen.burfinal.structure.Blueprints;
import io.github.azenenen.burfinal.structure.Buildings;
import io.github.azenenen.burfinal.structure.Turn;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

class DiscoveryTest {

    private static final String TOWER = "burfinal:shattered_watchers_tower";
    @TempDir
    Path folder;
    private Game game = new Game();

    public static final class Seen implements Listener {
        final List<String> all = new ArrayList<>();

        @EventHandler
        public void onDiscover(StructureDiscoverEvent event) {
            all.add(event.player().getName() + " " + event.structure().id());
        }
    }

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    private Arena tower(String name) throws Exception {
        var world = game.arena(name);
        Buildings.generate(world, Blueprints.load().get(TOWER), Turn.LEFT);
        return world;
    }

    private Seen watch() {
        var seen = new Seen();
        game.server.getPluginManager().registerEvents(seen, MockBukkit.createMockPlugin("Watcher"));
        return seen;
    }

    @Test
    void aStructureIsFoundOnceByEveryPlayerAndForever() throws Exception {
        var seen = watch();
        var world = tower("tower");
        var ayu = game.player("Ayu", 0, 0);
        game.run(60);
        assertEquals(List.of(), seen.all);
        assertFalse(game.api().hasDiscovered(ayu, TOWER));

        ayu.teleport(new Location(world, 0, Arena.FLOOR, 0));
        assertTrue(game.until(() -> game.api().hasDiscovered(ayu, TOWER)));
        game.run(100);
        // The same kind of building somewhere else is not new.
        ayu.teleport(new Location(tower("second"), 0, Arena.FLOOR, 0));
        game.run(100);
        assertEquals(List.of("Ayu " + TOWER), seen.all);
        var budi = game.player("Budi", 0, 0);
        budi.teleport(new Location(world, 0, Arena.FLOOR, 0));
        assertTrue(game.until(() -> game.api().hasDiscovered(budi, TOWER)));
        assertEquals(2, seen.all.size());

        game.stop();
        var kept = game.keep(folder);
        game.close();
        game = Game.again(kept);
        seen = watch();
        var again = game.player("Ayu", 0, 0);
        assertTrue(game.until(() -> game.api().hasDiscovered(again, TOWER)), ayu.getUniqueId() + " " + again.getUniqueId() + " " + game.<Discoveries>part("explorer", "discoveries").loaded(again.getUniqueId()));
        again.teleport(new Location(tower("tower"), 0, Arena.FLOOR, 0));
        game.run(100);
        assertEquals(List.of(), seen.all);
    }

    @Test
    void spectatorsFindNothing() throws Exception {
        var world = tower("tower");
        var ayu = game.player("Ayu", 0, 0);
        ayu.setGameMode(GameMode.SPECTATOR);
        ayu.teleport(new Location(world, 0, Arena.FLOOR, 0));
        game.run(100);
        assertFalse(game.api().hasDiscovered(ayu, TOWER));
    }

    /** Somebody joins and leaves before the database has answered. */
    @Test
    void nothingStaysInMemoryAfterAShortVisit() {
        var ayu = game.player("Ayu", 0, 0);
        ayu.disconnect();
        game.settle();
        assertFalse(game.<Discoveries>part("explorer", "discoveries").loaded(ayu.getUniqueId()));
    }
}
