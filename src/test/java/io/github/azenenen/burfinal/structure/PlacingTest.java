package io.github.azenenen.burfinal.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.sim.Arena;
import java.nio.file.Path;
import java.util.List;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Structures that a command builds and takes away. */
class PlacingTest {

    @TempDir
    Path folder;
    private Game game;
    private PlayerMock admin;

    @BeforeEach
    void open() {
        game = new Game();
        admin = admin();
    }

    private PlayerMock admin() {
        var player = game.player("Admin", 0, 0);
        player.setOp(true);
        player.setGameMode(GameMode.CREATIVE);
        game.run(40);
        return player;
    }

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    private Sites sites() {
        return game.part("encounters", "sites");
    }

    /** Runs a command and waits until it has answered this. */
    private void run(String command, String expected) {
        read();
        admin.performCommand(command);
        var answer = new StringBuilder();
        var found = game.until(() -> answer.append(read()).indexOf(expected) >= 0);
        assertTrue(found, command + " should have said \"" + expected + "\", but said:\n" + answer);
    }

    private String read() {
        var text = new StringBuilder();
        for (var line = admin.nextComponentMessage(); line != null; line = admin.nextComponentMessage()) {
            text.append(PlainTextComponentSerializer.plainText().serialize(line)).append('\n');
        }
        return text.toString();
    }

    private Material[][][] around() {
        var all = new Material[80][60][80];
        for (int x = 0; x < 80; x++) {
            for (int y = 0; y < 60; y++) {
                for (int z = 0; z < 80; z++) {
                    all[x][y][z] = game.world.getBlockAt(x - 40, y - 20, z - 40).getType();
                }
            }
        }
        return all;
    }

    /** Built by command, it is recognised with its direction and works like one of the world generation. Then it leaves no trace. */
    @ParameterizedTest
    @EnumSource(Turn.class)
    void aBuildingAppearsAndDisappearsCompletely(Turn turn) {
        // Not the plain ground, so that it matters what comes back.
        game.world.getBlockAt(3, Arena.FLOOR, 2).setType(Material.OAK_LOG);
        game.world.getBlockAt(-2, Arena.FLOOR - 1, 4).setType(Material.SAND);
        var before = around();
        run("structure spawn rift_obelisk test:arena 0 5 0 " + turn.ordinal() * 90 + " preview", "Nothing was changed");
        assertEquals(0, sites().known().size());
        run("structure spawn rift_obelisk test:arena 0 5 0 " + turn.ordinal() * 90, "Remove it");
        var site = sites().known().iterator().next();
        assertEquals(turn, site.turn().orElseThrow());
        assertTrue(site.contains(admin.getLocation(), 0));

        var blueprint = site.blueprint();
        var blocks = Buildings.blocks(blueprint);
        for (int x = 0; x < blueprint.wide(); x++) {
            for (int y = 0; y < blueprint.high(); y++) {
                for (int z = 0; z < blueprint.deep(); z++) {
                    var at = game.world.getBlockAt(site.x() + turn.x(x, z, blueprint.wide(), blueprint.deep()), site.y() + y, site.z() + turn.z(x, z, blueprint.wide(), blueprint.deep()));
                    if (blocks[x][y][z] != null) {
                        assertEquals(blocks[x][y][z], at.getType(), at.toString());
                    }
                }
            }
        }
        assertEquals(1, site.markers(game.world, "altar").size());
        assertTrue(io.github.azenenen.burfinal.loot.LootService.profileOf(site.block(game.world, blueprint.chests().getFirst().spot())).isPresent());

        run("structure remove " + site.id(), "Removed");
        assertEquals(0, sites().known().size());
        assertTrue(java.util.Arrays.deepEquals(before, around()));
    }

    @Test
    void nothingIsBuiltWhereItWouldDestroySomething() {
        run("structure spawn rift_obelisk test:arena 0 5 0 0", "Remove it");
        run("structure spawn rift_obelisk test:arena 5 5 5 0", "overlap with rift_obelisk-");
        run("structure spawn rift_obelisk test:arena 0 318 0 0", "this world goes from -64 to 319");
        run("structure spawn rift_obelisk test:arena 5000 5 5000 0", "chunks are loaded");
        game.world.getBlockAt(60, Arena.FLOOR, 60).setType(Material.CHEST);
        game.world.getBlockAt(60, Arena.FLOOR, 60).getState();
        run("structure spawn rift_obelisk test:arena 60 5 60 0", "1 chests");
        assertEquals(1, sites().known().size());
    }

    /** It is still known and can still be removed. */
    @Test
    void aBuildingSurvivesARestart() {
        run("structure spawn rift_obelisk test:arena 0 5 0 90", "Remove it");
        var id = sites().known().iterator().next().id();
        game.stop();
        var kept = game.keep(folder);
        game.close();
        game = Game.again(kept);
        admin = admin();
        var site = sites().byId(id).orElseThrow();
        assertTrue(site.placed());
        assertEquals(Turn.RIGHT, site.turn().orElseThrow());
        run("structure remove " + id, "Removed");
        assertEquals(Material.GRASS_BLOCK, game.world.getBlockAt(0, Arena.FLOOR - 1, 0).getType());
    }

    /** A building of the world is not a building of a command. */
    @Test
    void generatedBuildingsStay() throws Exception {
        var world = game.arena("other");
        Buildings.generate(world, Blueprints.load().get("burfinal:rift_obelisk"), Turn.NONE);
        admin.teleport(new Location(world, 0, Arena.FLOOR, 0));
        assertTrue(game.until(() -> !sites().known().isEmpty()));
        run("structure remove " + sites().known().iterator().next().id(), "belongs to the world");
    }
}
