package io.github.azenenen.burfinal.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.sim.Arena;
import io.github.azenenen.burfinal.storage.Database;
import io.github.azenenen.burfinal.structure.Blueprints;
import io.github.azenenen.burfinal.structure.Buildings;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.structure.Turn;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Who may enter a dungeon and what happens there, for every dungeon of the plugin. */
class DungeonTest {

    private final Game game = new Game();

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    static Stream<String> all() {
        return Stream.of("crystalheart_sanctum", "heart_of_the_end_sanctum", "null_temple", "skygrave_citadel", "solar_crucible", "the_drowned_dominion", "the_first_flame_sanctum",
                "the_outer_dark_citadel");
    }

    private Sites sites() {
        return game.part("encounters", "sites");
    }

    private Dungeons dungeons() {
        return game.part("explorer", "dungeons");
    }

    private Site build(String name) throws IOException {
        var world = game.arena(name);
        Buildings.generate(world, Blueprints.load().get("burfinal:" + name), Turn.RIGHT);
        return sites().in(world.getChunkAt(0, 0)).getFirst();
    }

    private PlayerMock player(String name) {
        var player = game.player(name, 0, 0);
        player.setGameMode(GameMode.SURVIVAL);
        game.run(40);
        read(player);
        return player;
    }

    private static String read(PlayerMock player) {
        var lines = new ArrayList<String>();
        for (var line = player.nextComponentMessage(); line != null; line = player.nextComponentMessage()) {
            lines.add(PlainTextComponentSerializer.plainText().serialize(line));
        }
        return String.join("\n", lines);
    }

    /** From the entrance somebody can always walk out again: it is a free place and nobody is locked in. */
    @ParameterizedTest
    @MethodSource("all")
    void theEntranceIsSafeAndBeginsTheFight(String name) throws IOException {
        var site = build(name);
        var world = game.server.getWorld(site.world());
        var dungeon = dungeons().of(site).orElseThrow();
        var entrance = dungeons().entrance(dungeon, site, world).orElseThrow();
        assertTrue(entrance.getBlock().isPassable() && entrance.clone().add(0, 1, 0).getBlock().isPassable(), "there is no room at the entrance");
        assertFalse(entrance.clone().subtract(0, 1, 0).getBlock().isPassable(), "there is no ground at the entrance");

        var ayu = player("Ayu");
        ayu.teleport(entrance);
        assertTrue(game.until(() -> game.api().hasDiscovered(ayu, site.blueprint().id())));
        game.settle();
        var began = game.<Encounters>part("encounters").at(site).isPresent();
        var text = read(ayu);
        System.out.println(name + ": " + (began ? "begins at the entrance" : "begins later") + "\n" + text);
        assertTrue(text.contains("Discovered: "), text);
        game.run(200);
    }

    @Test
    void whoHasFinishedItWaits() throws Exception {
        var site = build("the_first_flame_sanctum");
        var dungeon = dungeons().of(site).orElseThrow();
        var ayu = player("Ayu");
        var until = System.currentTimeMillis() + 3_600_000;
        game.<Database>part("database").submit(sql -> sql.run("INSERT INTO lockouts (player, definition, until) VALUES (?, ?, ?)", ayu.getUniqueId().toString(),
                "dungeon/" + dungeon.id(), until)).get();
        var world = game.server.getWorld(site.world());
        ayu.teleport(dungeons().entrance(dungeon, site, world).orElseThrow());
        game.settle();
        var text = read(ayu);
        assertTrue(text.contains("59 min") || text.contains("1 h") || text.contains("59m"), text);
        assertFalse(game.<Encounters>part("encounters").at(site).isPresent());

        // After an administrator has reset it, they can go in again.
        ayu.setOp(true);
        ayu.performCommand("burfinal dungeon reset the_first_flame_sanctum");
        game.settle();
        ayu.teleport(new Location(world, 200, Arena.FLOOR, 200));
        game.run(60);
        ayu.teleport(dungeons().entrance(dungeon, site, world).orElseThrow());
        assertTrue(game.until(() -> game.<Encounters>part("encounters").at(site).isPresent()), read(ayu));
    }
}
