package io.github.azenenen.burfinal.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.sim.Case;
import io.github.azenenen.burfinal.storage.Database;
import io.github.azenenen.burfinal.structure.Blueprints;
import io.github.azenenen.burfinal.structure.Buildings;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.structure.Turn;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.block.TileState;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The chests of a real building: who finds what, when it is filled again, and that nothing exists twice. */
class LootTest {

    private static final String STRUCTURE = "burfinal:shattered_watchers_tower";
    @TempDir
    Path folder;
    private Game game;
    private Block chest;

    private void open(Game started) throws IOException {
        game = started;
        var blueprint = Blueprints.load().get(STRUCTURE);
        Buildings.generate(game.world, blueprint, Turn.NONE);
        assertEquals(Turn.NONE, game.<Sites>part("encounters", "sites").turn(site(), game.world).orElseThrow());
        chest = site().block(game.world, blueprint.chests().getFirst().spot());
        assertTrue(chest.getState() instanceof Container, chest.toString());
    }

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    private Site site() {
        return game.<Sites>part("encounters", "sites").in(game.world.getChunkAt(0, 0)).getFirst();
    }

    private PlayerMock player(String name) {
        var player = game.player(name, 0, 0);
        player.setGameMode(GameMode.SURVIVAL);
        player.teleport(new Location(game.world, chest.getX() + 1.5, chest.getY(), chest.getZ() + 0.5));
        game.run(40);
        return player;
    }

    private static Consumer<Path> profiles(String old, String text) {
        return folder -> {
            try (var files = Files.list(folder.resolve("loot/profiles"))) {
                for (var file : files.toList()) {
                    Files.writeString(file, Files.readString(file).replace(old, text));
                }
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        };
    }

    /** @return whether Minecraft would not open the block */
    private boolean click(PlayerMock player) {
        var event = new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, null, chest, BlockFace.UP, EquipmentSlot.HAND);
        event.callEvent();
        return event.useInteractedBlock() == Event.Result.DENY;
    }

    private static boolean looksAtLoot(PlayerMock player) {
        return player.getOpenInventory().getTopInventory() instanceof Case shown && shown.getHolder() instanceof LootService.Open;
    }

    private Inventory look(PlayerMock player) {
        assertTrue(click(player), "nobody sees the inventory of the block itself");
        assertTrue(game.until(() -> looksAtLoot(player)), "nothing was shown");
        return player.getOpenInventory().getTopInventory();
    }

    private void leave(PlayerMock player) {
        if (looksAtLoot(player)) {
            new InventoryCloseEvent(player.getOpenInventory()).callEvent();
            player.setItemOnCursor(null);
            player.openInventory(player.getInventory());
        }
        game.run(3);
    }

    private static List<ItemStack> items(Inventory inventory) {
        return Arrays.stream(inventory.getContents()).filter(Objects::nonNull).filter(item -> !item.isEmpty()).toList();
    }

    private InventoryClickEvent press(PlayerMock player, int slot, ClickType click, InventoryAction action) {
        var event = new InventoryClickEvent(player.getOpenInventory(), InventoryType.SlotType.CONTAINER, slot, click, action);
        event.callEvent();
        return event;
    }

    /** Takes the first item out, as a server does it. */
    private ItemStack take(PlayerMock player) {
        var inventory = player.getOpenInventory().getTopInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            var item = inventory.getItem(slot);
            if (item != null && !item.isEmpty()) {
                assertFalse(press(player, slot, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY).isCancelled());
                inventory.setItem(slot, null);
                player.getInventory().addItem(item);
                game.run(2);
                return item;
            }
        }
        throw new AssertionError("The chest is empty");
    }

    @Test
    void everybodyFindsTheirOwnAndNothingTwice() throws IOException {
        open(new Game());
        var ayu = player("Ayu");
        var budi = player("Budi");
        var first = look(ayu);
        var before = items(first).size();
        assertTrue(before > 0);
        assertNotEquals(first, look(budi));
        take(ayu);
        leave(ayu);
        assertEquals(before - 1, items(look(ayu)).size(), "what was taken is gone");
        leave(ayu);
        leave(budi);

        // The same after the server was restarted.
        game.stop();
        var kept = game.keep(folder);
        game.close();
        open(Game.again(kept));
        assertEquals(before - 1, items(look(player2("Ayu", ayu))).size());
    }

    /** The same player on the next server. */
    private PlayerMock player2(String name, PlayerMock before) {
        var player = player(name);
        assertEquals(before.getUniqueId(), player.getUniqueId());
        return player;
    }

    @Test
    void aSharedChestIsTheSameForEverybody() throws IOException {
        open(new Game(profiles("mode: PER_PLAYER", "mode: SHARED")));
        var ayu = player("Ayu");
        var budi = player("Budi");
        var one = look(ayu);
        assertEquals(one, look(budi), "both look into the same inventory at the same time");
        var left = items(one).size() - 1;
        take(ayu);
        assertEquals(left, items(budi.getOpenInventory().getTopInventory()).size());
        leave(ayu);
        assertTrue(looksAtLoot(budi));
        leave(budi);
        assertEquals(left, items(look(player("Citra"))).size());
    }

    @Test
    void aPartySharesItsChest() throws IOException {
        open(new Game(profiles("mode: PER_PLAYER", "mode: PER_PARTY")));
        var ayu = player("Ayu");
        var budi = player("Budi");
        var team = game.server.getScoreboardManager().getMainScoreboard().registerNewTeam("friends");
        team.addEntry("Ayu");
        team.addEntry("Budi");
        assertEquals("team:friends", LootService.owner(LootProfile.Mode.PER_PARTY, ayu));
        assertEquals(LootService.owner(LootProfile.Mode.PER_PARTY, ayu), LootService.owner(LootProfile.Mode.PER_PARTY, budi));
        assertEquals(look(ayu), look(budi));
        assertNotEquals(look(ayu), look(player("Citra")));
    }

    private void hoursLater(int hours) throws Exception {
        game.<Database>part("database").submit(sql -> sql.run("UPDATE loot_periods SET since = since - ?", hours * 3_600_000L)).get();
        // The stored content belongs to a period that begins at the same time.
        game.<Database>part("database").submit(sql -> sql.run("UPDATE loot SET period = period - ?", hours * 3_600_000L)).get();
    }

    @Test
    void theChestIsFilledAgainAfterItsTime() throws Exception {
        open(new Game());
        var ayu = player("Ayu");
        look(ayu);
        while (!items(ayu.getOpenInventory().getTopInventory()).isEmpty()) {
            take(ayu);
        }
        leave(ayu);
        hoursLater(1);
        assertTrue(items(look(ayu)).isEmpty(), "too early");
        leave(ayu);
        var mine = items(ayu.getInventory());
        hoursLater(2000);
        assertFalse(items(look(ayu)).isEmpty(), "too late");
        assertEquals(mine, items(ayu.getInventory()), "nobody touches what a player owns");
    }

    @Test
    void anAdministratorFillsItAtOnce() throws IOException {
        open(new Game());
        var ayu = player("Ayu");
        ayu.setOp(true);
        look(ayu);
        while (!items(ayu.getOpenInventory().getTopInventory()).isEmpty()) {
            take(ayu);
        }
        // It is even open while that happens, and what was open is not written over the new content.
        ayu.performCommand("burfinal loot reset " + site().id());
        game.run(60);
        leave(ayu);
        game.settle();
        assertFalse(items(look(ayu)).isEmpty());
    }

    @Test
    void nothingCanBePutIntoIt() throws IOException {
        open(new Game());
        var ayu = player("Ayu");
        var shown = look(ayu);
        int empty = shown.firstEmpty();
        ayu.setItemOnCursor(new ItemStack(Material.DIAMOND));
        assertTrue(press(ayu, empty, ClickType.LEFT, InventoryAction.PLACE_ALL).isCancelled());
        assertTrue(press(ayu, empty, ClickType.LEFT, InventoryAction.SWAP_WITH_CURSOR).isCancelled());
        assertTrue(press(ayu, shown.getSize() + 1, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY).isCancelled());
        assertTrue(press(ayu, empty, ClickType.DOUBLE_CLICK, InventoryAction.COLLECT_TO_CURSOR).isCancelled());
        var drag = new InventoryDragEvent(ayu.getOpenInventory(), null, new ItemStack(Material.DIAMOND), false, java.util.Map.of(empty, new ItemStack(Material.DIAMOND)));
        drag.callEvent();
        assertTrue(drag.isCancelled());
        // Their own inventory works as always.
        assertFalse(press(ayu, shown.getSize() + 1, ClickType.LEFT, InventoryAction.PICKUP_ALL).isCancelled());
    }

    @Test
    void nobodyDestroysOrEmptiesTheBlock() throws IOException {
        open(new Game());
        var ayu = player("Ayu");
        var broken = new BlockBreakEvent(chest, ayu);
        broken.callEvent();
        assertTrue(broken.isCancelled());
        ayu.setGameMode(GameMode.CREATIVE);
        ayu.setOp(true);
        broken = new BlockBreakEvent(chest, ayu);
        broken.callEvent();
        assertFalse(broken.isCancelled(), "administrators in creative mode can");

        var hopper = new Case(null, 5, InventoryType.HOPPER);
        var move = new InventoryMoveItemEvent(new Case((Container) chest.getState(false), 27, InventoryType.CHEST), new ItemStack(Material.STONE), hopper, true);
        move.callEvent();
        assertTrue(move.isCancelled());
    }

    /** What other chests contain is none of our business. */
    @Test
    void otherChestsStayAsTheyAre() throws IOException {
        open(new Game());
        var ayu = player("Ayu");
        chest = game.world.getBlockAt(chest.getX(), chest.getY() + 60, chest.getZ());
        chest.setType(Material.CHEST);
        assertFalse(chest.getState(false) instanceof TileState state && state.getPersistentDataContainer().has(LootService.PROFILE));
        assertFalse(click(ayu));
        var broken = new BlockBreakEvent(chest, ayu);
        broken.callEvent();
        assertFalse(broken.isCancelled());
    }

    /** Both players click in the same moment, before the database has answered. */
    @Test
    void manyClicksAreOneContent() throws IOException {
        open(new Game(profiles("mode: PER_PLAYER", "mode: SHARED")));
        var players = new ArrayList<PlayerMock>();
        for (int i = 0; i < 5; i++) {
            players.add(player("P" + i));
        }
        for (int i = 0; i < 3; i++) {
            players.forEach(this::click);
        }
        game.until(() -> players.stream().anyMatch(LootTest::looksAtLoot));
        game.run(10);
        assertEquals(1, players.stream().map(this::look).distinct().count());
    }
}
