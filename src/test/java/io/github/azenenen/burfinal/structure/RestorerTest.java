package io.github.azenenen.burfinal.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.Logs;
import io.github.azenenen.burfinal.loot.LootService;
import io.github.azenenen.burfinal.sim.Arena;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Buildings into which the landscape has grown, as it happened to a Null Temple on a real server. */
class RestorerTest {

    private static final String TEMPLE = "burfinal:null_temple";
    private Game game;
    private Arena world;
    private Site site;

    @BeforeEach
    void open() {
        game = new Game();
        world = game.arena("wastes");
    }

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    private void build(String structure, Turn turn) throws Exception {
        Buildings.generate(world, Blueprints.load().get(structure), turn);
        site = game.<Sites>part("encounters", "sites").in(world.getChunkAt(0, 0)).getFirst();
        assertEquals(turn, game.<Sites>part("encounters", "sites").turn(site, world).orElseThrow());
    }

    private Block altar() {
        return site.markers(world, "altar").getFirst();
    }

    /** What the spire of a neighbouring chunk has done to the temple. */
    private void spire() {
        var middle = altar();
        for (int x = -3; x <= 3; x++) {
            for (int y = -2; y <= 7; y++) {
                for (int z = -3; z <= 3; z++) {
                    middle.getRelative(x, y, z).setType(Material.COBBLED_DEEPSLATE);
                }
            }
        }
        site.block(world, site.blueprint().chests().getFirst().spot()).setType(Material.SMOOTH_BASALT);
    }

    /** Somebody who is still a few chunks away. */
    private PlayerMock visitor() {
        var player = game.player("Ayu", 0, 0);
        player.teleport(new Location(world, 100, Arena.FLOOR, 0));
        return player;
    }

    /** Waits for the repair, which happens in small steps. */
    private void whole() {
        assertTrue(game.until(() -> altar().getType() == Material.LODESTONE));
        assertTrue(game.until(() -> !game.<Works>part("works").busy()));
        assertEquals(List.of(), wrong());
    }

    /** Every block that is not as it was planned. */
    private List<String> wrong() {
        var blueprint = site.blueprint();
        var plan = Buildings.blocks(blueprint);
        var wrong = new ArrayList<String>();
        for (int x = 0; x < blueprint.wide(); x++) {
            for (int y = 0; y < blueprint.high(); y++) {
                for (int z = 0; z < blueprint.deep(); z++) {
                    var block = site.block(world, new Blueprint.Spot(x, y, z));
                    if (plan[x][y][z] != null && plan[x][y][z] != block.getType()) {
                        wrong.add(x + " " + y + " " + z + " " + plan[x][y][z] + " is " + block.getType());
                    }
                }
            }
        }
        return wrong;
    }

    @ParameterizedTest
    @EnumSource(Turn.class)
    void aBuriedAltarIsThereAgainBeforeAnybodyArrives(Turn turn) throws Exception {
        build(TEMPLE, turn);
        assertEquals(List.of(), wrong());
        spire();
        assertTrue(wrong().size() > 300, wrong().toString());
        visitor();
        whole();
        for (var chest : site.blueprint().chests()) {
            assertEquals(chest.profile(), LootService.profileOf(site.block(world, chest.spot())).orElseThrow());
        }
        assertEquals(turn, site.turn().orElseThrow());
    }

    /** Without anything missing, blocks in the rooms are reason enough. But only as long as nobody can have put them there. */
    @Test
    void aFilledRoomIsEmptiedOnlyIfNobodyWasThere() throws Exception {
        build(TEMPLE, Turn.NONE);
        var rooms = site.blueprint().rooms().stream().map(spot -> site.block(world, spot)).toList();
        rooms.subList(0, 6).forEach(block -> block.setType(Material.STONE));
        world.inhabited = 20_000;
        visitor();
        game.run(200);
        assertEquals(Material.STONE, rooms.getFirst().getType());

        var second = game.arena("second");
        world = second;
        build(TEMPLE, Turn.NONE);
        rooms = site.blueprint().rooms().stream().map(spot -> site.block(second, spot)).toList();
        rooms.subList(0, 6).forEach(block -> block.setType(Material.STONE));
        game.server.getPlayerExact("Ayu").teleport(new Location(second, 100, Arena.FLOOR, 0));
        var first = rooms.getFirst();
        assertTrue(game.until(() -> first.getType().isAir()));
        whole();
    }

    /** A temple that players know already, from before this version. */
    @Test
    void aKnownBuildingIsRepairedIfItsAltarIsMissing() throws Exception {
        build(TEMPLE, Turn.LEFT);
        spire();
        world.inhabited = 500_000;
        visitor();
        whole();
    }

    @Test
    void nothingIsRepairedWhereSomebodyKeepsSomething() throws Exception {
        build(TEMPLE, Turn.NONE);
        spire();
        world.inhabited = 500_000;
        var chest = site.block(world, site.blueprint().rooms().getFirst());
        chest.setType(Material.CHEST);
        ((Container) chest.getState()).getInventory().addItem(ItemStack.of(Material.DIAMOND, 3));
        visitor();
        assertTrue(game.until(() -> !game.complaints().isEmpty()));
        assertTrue(game.complaints().getFirst().toString().contains("somebody keeps something in it at " + chest.getX()), game.complaints().toString());
        assertEquals(Material.CHEST, chest.getType());
        assertEquals(Material.COBBLED_DEEPSLATE, altar().getType());
        game.run(400);
        // Once is enough.
        assertEquals(1, game.complaints().size());
        Logs.forget();
    }

    /** Up to version 0.11.0, a chest could stand where the other half of a bed was. Players use such a building, so everything else stays as they left it. */
    @Test
    void halfABedDisappearsAlsoWherePlayersLive() throws Exception {
        build(TEMPLE, Turn.RIGHT);
        world.inhabited = 500_000;
        var rooms = site.blueprint().rooms().stream().map(spot -> site.block(world, spot)).toList();
        var half = rooms.get(0);
        half.setBlockData(org.bukkit.Bukkit.createBlockData("minecraft:red_bed[facing=east,part=foot]"));
        var own = rooms.get(1);
        own.setType(Material.OAK_PLANKS);
        visitor();
        assertTrue(game.until(() -> half.getType().isAir()));
        assertEquals(Material.OAK_PLANKS, own.getType());
    }

    @Test
    void timeIsNoDamage() {
        var block = world.getBlockAt(0, 50, 0);
        for (var pair : List.of("grass_block dirt", "cave_air snow", "cave_air short_grass", "cave_air cave_air", "cave_air air", "fire air", "copper_block oxidized_copper", "cut_copper waxed_exposed_cut_copper",
                "tube_coral_block dead_tube_coral_block", "water ice", "stone stone")) {
            block.setType(Material.matchMaterial(pair.split(" ")[1]));
            assertFalse(Restorer.differs(org.bukkit.Bukkit.createBlockData(pair.split(" ")[0]), block, true), pair);
        }
        for (var pair : List.of("stone air", "cave_air stone", "cave_air oak_leaves", "lodestone cobbled_deepslate", "stone_bricks azalea_leaves", "chest cave_air", "water stone")) {
            block.setType(Material.matchMaterial(pair.split(" ")[1]));
            assertTrue(Restorer.differs(org.bukkit.Bukkit.createBlockData(pair.split(" ")[0]), block, true), pair);
        }
        // Trees may grow next to a building, but not in its rooms. In the sea, the way to it is full of water.
        block.setType(Material.OAK_LEAVES);
        assertFalse(Restorer.differs(org.bukkit.Bukkit.createBlockData("cave_air"), block, false));
        block.setType(Material.STONE);
        assertTrue(Restorer.differs(org.bukkit.Bukkit.createBlockData("cave_air"), block, false));
        block.setType(Material.WATER);
        assertFalse(Restorer.differs(org.bukkit.Bukkit.createBlockData("air"), block, true));
        assertTrue(Restorer.differs(org.bukkit.Bukkit.createBlockData("cave_air"), block, true));
    }

    /** An administrator has cleared the place for something else. */
    @Test
    void aBuildingThatWasTornDownStaysAway() throws Exception {
        build("burfinal:rift_obelisk", Turn.NONE);
        for (int x = 0; x < site.wide(); x++) {
            for (int y = site.blueprint().ground() + 1; y < site.blueprint().high(); y++) {
                for (int z = 0; z < site.deep(); z++) {
                    world.getBlockAt(site.x() + x, site.y() + y, site.z() + z).setType(Material.AIR);
                }
            }
        }
        visitor();
        game.run(300);
        assertEquals(Material.AIR, altar().getType());
    }

    @Test
    void theOwnerCanTurnItOff() throws Exception {
        off();
        build(TEMPLE, Turn.NONE);
        spire();
        visitor();
        game.run(300);
        assertEquals(Material.COBBLED_DEEPSLATE, altar().getType());
        // The command still works.
        var admin = game.player("Admin", 0, 0);
        admin.setOp(true);
        admin.teleport(new Location(world, 0, Arena.FLOOR, 0));
        game.run(5);
        admin.performCommand("burfinal structure repair");
        whole();
    }

    /** A fight changes blocks, too. If it begins while the building is compared, that has to wait. */
    @Test
    void aFightThatBeginsInTheMeantimeIsNotDisturbed() throws Exception {
        off();
        var fight = new java.util.concurrent.atomic.AtomicBoolean(true);
        var asked = new java.util.concurrent.atomic.AtomicInteger();
        Works works = game.part("works");
        var restorer = new Restorer(game.part("encounters", "sites"), works, game.part("database"), game.part("restorer", "mainThread"), site -> fight.get() && asked.incrementAndGet() > 1, org.slf4j.LoggerFactory.getLogger("BurFinal"));
        build(TEMPLE, Turn.NONE);
        spire();
        var player = visitor();
        restorer.around(player);
        assertTrue(game.until(() -> {
            restorer.tick(game.server);
            return asked.get() > 5;
        }), "it was not looked at again");
        assertFalse(works.busy());
        assertEquals(Material.COBBLED_DEEPSLATE, altar().getType());
        assertEquals(List.of(), game.complaints());
        fight.set(false);
        assertTrue(game.until(() -> {
            restorer.tick(game.server);
            return altar().getType() == Material.LODESTONE;
        }));
        whole();
    }

    /** Another server on which nothing is repaired by itself. */
    private void off() {
        game.close();
        game = new Game(folder -> {
            try {
                var file = folder.resolve("config.yml");
                java.nio.file.Files.writeString(file, java.nio.file.Files.readString(file).replace("repair-structures: true", "repair-structures: false"));
            } catch (java.io.IOException exception) {
                throw new java.io.UncheckedIOException(exception);
            }
        });
        world = game.arena("wastes");
    }

    @Test
    void nobodyTakesTheAltarAway() throws Exception {
        build(TEMPLE, Turn.BACK);
        var player = visitor();
        player.setGameMode(GameMode.SURVIVAL);
        assertFalse(new BlockBreakEvent(altar(), player).callEvent());
        player.setGameMode(GameMode.CREATIVE);
        assertFalse(new BlockBreakEvent(altar(), player).callEvent());
        var wall = site.block(world, site.blueprint().prints().getFirst().spot());
        assertTrue(new BlockBreakEvent(wall, player).callEvent());
        player.setOp(true);
        assertTrue(new BlockBreakEvent(altar(), player).callEvent());
        // A lodestone that somebody has brought is only a lodestone.
        player.setOp(false);
        var own = world.getBlockAt(90, Arena.FLOOR, 0);
        own.setType(Material.LODESTONE);
        assertTrue(new BlockBreakEvent(own, player).callEvent());

        var blocks = new ArrayList<>(List.of(altar(), wall, own));
        new EntityExplodeEvent(player, altar().getLocation(), blocks, 1, org.bukkit.ExplosionResult.DESTROY).callEvent();
        assertEquals(List.of(wall, own), blocks);
    }
}
