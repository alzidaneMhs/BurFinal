package io.github.azenenen.burfinal.encounter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.BurFinalPlugin;
import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.api.ApiException;
import io.github.azenenen.burfinal.api.EncounterState;
import io.github.azenenen.burfinal.boss.Boss;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.entity.EntityFactory;
import io.github.azenenen.burfinal.reward.Rewards;
import io.github.azenenen.burfinal.sim.Arena;
import io.github.azenenen.burfinal.sim.Lenient;
import io.github.azenenen.burfinal.structure.Buildings;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.structure.Turn;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Item;
import org.bukkit.entity.Zombie;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** What can go wrong around a fight: players who leave, a server that stops, files that are read again. */
class CourseTest {

    private Game game;
    private Encounters encounters;

    @TempDir
    Path kept;

    @BeforeEach
    void open() {
        use(new Game());
    }

    private void use(Game next) {
        game = next;
        encounters = game.part("encounters");
    }

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    private Content content() {
        return game.part("content");
    }

    private PlayerMock fighter(String name, double x) {
        var player = game.player(name, x, 0);
        player.getAttribute(Attribute.MAX_HEALTH).setBaseValue(1000);
        player.setHealth(1000);
        return player;
    }

    private void boss(String boss, org.bukkit.Location at) {
        try {
            game.api().spawnBoss(boss, at);
        } catch (ApiException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private Encounter spawn(String boss) {
        boss(boss, game.ground(0, 0));
        game.until(() -> encounters.running().stream().anyMatch(one -> one.main() != null && one.main().state().alive()));
        var encounter = encounters.running().iterator().next();
        for (int i = 0; i < 1_000 && !encounter.main().present(); i++) {
            game.run(1);
        }
        game.run(20);
        return encounter;
    }

    private void hit(Boss boss, double part, PlayerMock by) {
        boss.entity().setNoDamageTicks(0);
        boss.entity().damage(boss.maxHealth() * part, by);
        game.run(5);
    }

    /** Hits until the fight is over. */
    private void defeat(Encounter encounter, PlayerMock... players) {
        for (int i = 0; encounter.state().running() && i < 600; i++) {
            for (var player : players) {
                player.setHealth(1000);
            }
            var by = players[i % players.length];
            if (encounter.main().present()) {
                hit(encounter.main(), 0.02, by);
            } else {
                game.run(5);
            }
        }
        assertEquals("", encounter.reason());
    }

    private static int items(PlayerMock player) {
        int count = 0;
        for (var item : player.getInventory().getStorageContents()) {
            count += item == null ? 0 : item.getAmount();
        }
        return count;
    }

    // --- Rewards ---

    @Test
    void everybodyIsRewardedOnce() throws Exception {
        var ayu = fighter("Ayu", 4);
        var encounter = spawn("burfinal:null_herald");
        defeat(encounter, ayu);
        assertTrue(game.until(() -> items(ayu) > 0));
        game.run(100);
        var first = items(ayu);

        Rewards rewards = game.part("rewards");
        rewards.grant(encounter.id(), "burfinal:null_herald", content().rewards().get("burfinal:null_herald"), Map.of(ayu.getUniqueId(), 1.0));
        rewards.claim(ayu, true);
        rewards.claim(ayu, true);
        assertTrue(game.until(() -> !rewards.busy()));
        game.run(20);
        assertEquals(first, items(ayu));
    }

    @Test
    void whoeverDidNothingGetsNothing() {
        var ayu = fighter("Ayu", 4);
        var idle = fighter("Idle", 20);
        var watcher = fighter("Watcher", 6);
        watcher.setGameMode(GameMode.SPECTATOR);
        var encounter = spawn("burfinal:null_herald");
        defeat(encounter, ayu);
        assertTrue(game.until(() -> items(ayu) > 0));
        game.run(50);
        assertEquals(0, items(idle));
        assertEquals(0, items(watcher));
        assertFalse(encounter.contributions().containsKey(watcher.getUniqueId()));
    }

    @Test
    void aRewardWaitsForWhoeverWasOffline() {
        var ayu = fighter("Ayu", 4);
        var budi = fighter("Budi", 5);
        var encounter = spawn("burfinal:null_herald");
        for (int i = 0; i < 10; i++) {
            hit(encounter.main(), 0.03, budi);
            hit(encounter.main(), 0.03, ayu);
        }
        game.run(300);
        budi.disconnect();
        defeat(encounter, ayu);
        assertTrue(game.until(() -> items(ayu) > 0));
        game.run(60);
        assertEquals(0, items(budi));
        budi.reconnect();
        assertTrue(game.until(() -> items(budi) > 0), "nothing after coming back, " + encounter.contributions());
    }

    private void fill(PlayerMock player) {
        // MockBukkit also puts things where armor belongs.
        for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        }
    }

    @Test
    void whatDoesNotFitFallsToTheGround() {
        var ayu = fighter("Ayu", 4);
        fill(ayu);
        defeat(spawn("burfinal:null_herald"), ayu);
        assertTrue(game.until(() -> !game.world.getEntitiesByClass(Item.class).isEmpty()), items(ayu) + " " + game.world.getEntities() + Lenient.SKIPPED);
        assertEquals(36 * 64, items(ayu));
        assertTrue(Lenient.SKIPPED.contains("ItemMock.setOwner"), "nobody else may take it");
    }

    @Test
    void orItWaits() {
        game.close();
        use(new Game(folder -> {
            try {
                var file = folder.resolve("config.yml");
                Files.writeString(file, Files.readString(file).replace("full-inventory: DROP", "full-inventory: KEEP"));
            } catch (IOException exception) {
                throw new java.io.UncheckedIOException(exception);
            }
        }));
        var ayu = fighter("Ayu", 4);
        fill(ayu);
        defeat(spawn("burfinal:null_herald"), ayu);
        game.run(200);
        Rewards rewards = game.part("rewards");
        assertTrue(game.until(() -> !rewards.busy()));
        assertEquals(36 * 64, items(ayu));
        assertEquals(List.of(), List.copyOf(game.world.getEntitiesByClass(Item.class)));
        ayu.getInventory().clear();
        ayu.performCommand("burfinal rewards");
        assertTrue(game.until(() -> items(ayu) > 0));
    }

    @Test
    void aRewardArrivesEvenIfTheServerStopsInThatSecond() throws SQLException {
        var ayu = fighter("Ayu", 4);
        var encounter = spawn("burfinal:null_herald");
        for (int i = 0; encounter.state().running() && i < 2_000; i++) {
            ayu.setHealth(1000);
            encounter.main().entity().setNoDamageTicks(0);
            encounter.main().entity().damage(encounter.main().maxHealth() * 0.02, ayu);
            if (encounter.state().running()) {
                game.run(8);
            }
        }
        // Not a single tick later.
        game.stop();
        assertTrue(items(ayu) > 0);
        try (var sql = DriverManager.getConnection("jdbc:sqlite:" + game.keep(kept).resolve("data/burfinal.db")); var rows = sql.createStatement()
                .executeQuery("SELECT COUNT(*), COUNT(claimed_at) FROM rewards")) {
            assertEquals(1, rows.getInt(1));
            assertEquals(1, rows.getInt(2));
        }
    }

    // --- Leaving and coming back ---

    @Test
    void aFightEndsWhenEverybodyHasLeft() {
        var ayu = fighter("Ayu", 4);
        var encounter = spawn("burfinal:null_herald");
        hit(encounter.main(), 0.1, ayu);
        ayu.disconnect();
        game.run(encounter.definition().rules().emptyAfter() + encounter.definition().rules().pauseLimit() + 200);
        assertFalse(encounter.state().running());
        assertEquals(List.of(), List.copyOf(encounters.running()));
        assertEquals(List.of(), game.world.getEntities().stream().filter(entity -> !(entity instanceof PlayerMock)).toList());
    }

    @Test
    void whoeverComesBackInTimeGoesOn() {
        var ayu = fighter("Ayu", 4);
        var encounter = spawn("burfinal:null_herald");
        hit(encounter.main(), 0.1, ayu);
        var health = encounter.main().percent();
        ayu.disconnect();
        game.run(100);
        ayu.reconnect();
        ayu.teleport(game.ground(4, 0));
        game.run(40);
        assertTrue(encounter.state().running());
        assertTrue(encounter.main().percent() <= health + 0.01);
        defeat(encounter, ayu);
        assertTrue(game.until(() -> items(ayu) > 0));
    }

    // --- The server ---

    @Test
    void nothingIsLeftWhenTheServerStops() throws SQLException {
        var ayu = fighter("Ayu", 4);
        var encounter = spawn("burfinal:crystalheart_sovereign");
        hit(encounter.main(), 0.02, ayu);
        game.stop();
        assertEquals(EncounterState.CANCELLED, encounter.state() == EncounterState.CLEANING_UP ? EncounterState.CANCELLED : encounter.state());
        assertEquals(List.of(), game.world.getEntities().stream().filter(entity -> !(entity instanceof PlayerMock)).toList());
        try (var sql = DriverManager.getConnection("jdbc:sqlite:" + game.keep(kept).resolve("data/burfinal.db")); var rows = sql.createStatement()
                .executeQuery("SELECT state, ended_at FROM encounters")) {
            assertEquals("CANCELLED", rows.getString(1));
            assertTrue(rows.getLong(2) > 0);
        }
    }

    private Site build(Arena world, String structure) throws ReflectiveOperationException {
        var field = Encounters.class.getDeclaredField("sites");
        field.setAccessible(true);
        var sites = (Sites) field.get(encounters);
        Buildings.generate(world, sites.blueprints().get(structure), Turn.LEFT);
        return sites.in(world.getChunkAt(0, 0)).getFirst();
    }

    @Test
    void aCrashIsCleanedUp() throws Exception {
        var ayu = fighter("Ayu", 4);
        var world = game.arena("crash");
        var site = build(world, "burfinal:heart_of_the_end_sanctum");
        var gate = site.markers(world, "gate").isEmpty() ? null : site.markers(world, "gate");
        encounters.blocks().change(Encounters.gate(site), List.of(world.getBlockAt(0, 4, 0)), Material.AIR.createBlockData(), 0);
        var before = Material.GRASS_BLOCK;
        encounters.progress(site, Encounters.COOLDOWN, System.currentTimeMillis() + 3_600_000);
        ayu.teleport(site.center(world));
        assertTrue(game.until(() -> game.api().hasDiscovered(ayu, "burfinal:heart_of_the_end_sanctum")));
        spawnedByForce(world);
        // The files as they are in the middle of everything: nobody has cleaned anything up.
        game.run(20);
        Thread.sleep(300);
        game.keep(kept);
        var id = ayu.getUniqueId();
        assertEquals(List.of(), game.complaints());
        game.close();

        use(Game.again(kept));
        var after = game.arena("crash");
        var same = build(after, "burfinal:heart_of_the_end_sanctum");
        after.getBlockAt(0, 4, 0).setType(Material.AIR);
        game.run(40);
        assertEquals(site.id(), same.id());
        assertTrue(encounters.cooldown(same) > 0);
        assertNotSame(site, same);
        var chunk = after.getChunkAt(0, 0);
        new org.bukkit.event.world.ChunkLoadEvent(chunk, false).callEvent();
        assertEquals(encounters.blocks().size(), 0);
        assertTrue(after.getBlockAt(0, 4, 0).getType() != Material.AIR, "the block is still missing, it was " + before + ", gate " + gate);
        var left = after.spawn(new org.bukkit.Location(after, 0, 5, 0), Zombie.class);
        left.getPersistentDataContainer().set(EntityFactory.OWNER, PersistentDataType.STRING, java.util.UUID.randomUUID().toString());
        var foreign = after.spawn(new org.bukkit.Location(after, 1, 5, 0), Zombie.class);
        new EntitiesLoadEvent(chunk, List.of(left, foreign)).callEvent();
        assertFalse(left.isValid());
        assertTrue(foreign.isValid());
        assertTrue(id != null);
    }

    private void spawnedByForce(Arena world) {
        boss("burfinal:null_herald", new org.bukkit.Location(world, 0, 5, 0));
        game.run(100);
        assertEquals(1, encounters.running().size());
    }

    // --- Files ---

    @Test
    void aFightKeepsItsSettingsWhenTheFilesAreReadAgain() throws IOException {
        var ayu = fighter("Ayu", 4);
        var encounter = spawn("burfinal:null_herald");
        var before = content();
        var file = game.plugin.getDataPath().resolve("bosses/null_herald.yml");
        if (Files.notExists(file)) {
            try (var all = Files.walk(game.plugin.getDataPath().resolve("bosses"))) {
                file = all.filter(one -> one.endsWith("null_herald.yml")).findFirst().orElseThrow();
            }
        }
        var text = Files.readString(file);
        assertTrue(text.contains("health: 500"));
        Files.writeString(file, text.replaceFirst("health: 500", "health: 4321"));
        reload();
        assertNotSame(before, content());
        assertEquals(4321, content().bosses().get("burfinal:null_herald").health());
        assertEquals(before.bosses().get("burfinal:null_herald").health(), encounter.main().maxHealth());
        defeat(encounter, ayu);
        assertTrue(game.until(() -> items(ayu) > 0));

        // Something wrong changes nothing at all.
        var good = content();
        Files.writeString(file, text.replaceFirst("health: 500", "health: many"));
        reload();
        assertEquals(good, content());
        assertTrue(game.complaints().getFirst().text().contains("null_herald.yml > attributes.max-health"), game.complaints().toString());
        io.github.azenenen.burfinal.Logs.forget();

        // And as soon as it is corrected, everything works again.
        Files.writeString(file, text.replaceFirst("health: 500", "health: 1234"));
        reload();
        assertEquals(1234, content().bosses().get("burfinal:null_herald").health());
    }

    private void reload() {
        try {
            var method = BurFinalPlugin.class.getDeclaredMethod("reload");
            method.setAccessible(true);
            method.invoke(game.plugin);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    // --- Damage ---

    @Test
    void noHitIsTooLarge() {
        var ayu = fighter("Ayu", 4);
        var encounter = spawn("burfinal:outer_dark");
        var boss = encounter.main();
        for (var amount : new double[] {1e12, Double.MAX_VALUE, Double.POSITIVE_INFINITY, Double.NaN, -50, 0}) {
            var before = boss.health();
            assertTrue(boss.present(), amount + ": " + encounter.state() + " " + encounter.reason() + " " + boss.state() + " " + before);
            boss.entity().setNoDamageTicks(0);
            boss.entity().damage(amount, ayu);
            assertTrue(boss.health() <= before && boss.health() >= before - boss.maxHealth() * 0.041, amount + ": " + before + " -> " + boss.health());
            assertTrue(Double.isFinite(boss.health()));
            game.run(12);
        }
        assertTrue(encounter.state().running());
        assertTrue(encounter.contributions().get(ayu.getUniqueId()).damage() <= boss.maxHealth() * 0.2);
    }

    @Test
    void twoFightsDoNotTouchEachOther() {
        var ayu = fighter("Ayu", 4);
        var first = spawn("burfinal:null_herald");
        var other = game.arena("other");
        var budi = fighter("Budi", 4);
        budi.teleport(new org.bukkit.Location(other, 4, 5, 0));
        boss("burfinal:null_herald", new org.bukkit.Location(other, 0, 5, 0));
        game.run(100);
        assertEquals(2, encounters.running().size());
        defeat(first, ayu);
        game.run(200);
        assertEquals(1, encounters.running().size());
        var second = encounters.running().iterator().next();
        assertTrue(second.state().running());
        assertEquals(java.util.Set.of(budi.getUniqueId()), second.contributions().keySet());
        assertEquals(0, items(budi));
    }
}
