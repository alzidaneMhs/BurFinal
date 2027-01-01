package io.github.azenenen.burfinal.guide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.discovery.Discoveries;
import io.github.azenenen.burfinal.discovery.Discoveries.Kind;
import io.github.azenenen.burfinal.item.Items;
import io.github.azenenen.burfinal.sim.Arena;
import io.github.azenenen.burfinal.structure.Blueprint;
import io.github.azenenen.burfinal.structure.Blueprints;
import io.github.azenenen.burfinal.structure.Buildings;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.structure.Turn;
import io.github.azenenen.burfinal.util.Text;
import io.github.azenenen.burfinal.worldgen.WorldgenKeys;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** What a player is told who has never heard of BurFinal. */
class GuideTest {

    private Game game;
    private Arena world;
    private PlayerMock ayu;

    @BeforeEach
    void open() {
        game = new Game();
        world = game.arena("burfinal:overworld");
        ayu = game.player("Ayu", 0, 0);
        assertTrue(game.until(() -> discoveries().loaded(ayu.getUniqueId())));
    }

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    private Discoveries discoveries() {
        return game.part("explorer", "discoveries");
    }

    private Guide guide() {
        return game.part("explorer", "guide");
    }

    private Content content() {
        return game.part("content");
    }

    private String read() {
        var text = new StringBuilder();
        for (var line = ayu.nextComponentMessage(); line != null; line = ayu.nextComponentMessage()) {
            text.append(Text.plain(line)).append('\n');
        }
        return text.toString();
    }

    private String hear(String expected) {
        var heard = new StringBuilder();
        assertTrue(game.until(() -> heard.append(read()).indexOf(expected) >= 0), () -> "\"" + expected + "\" was not said, but this:\n" + heard);
        return heard.toString();
    }

    private Site build(String structure, Turn turn) throws Exception {
        Buildings.generate(world, Blueprints.load().get("burfinal:" + structure), turn);
        return game.<Sites>part("encounters", "sites").in(world.getChunkAt(0, 0)).getFirst();
    }

    private void go(double x, double z) {
        ayu.teleport(new Location(world, x, Arena.FLOOR, z));
    }

    private void click(Block block, ItemStack item) {
        ayu.getInventory().setItemInMainHand(item);
        new PlayerInteractEvent(ayu, block == null ? Action.RIGHT_CLICK_AIR : Action.RIGHT_CLICK_BLOCK, item, block, BlockFace.UP, EquipmentSlot.HAND).callEvent();
    }

    private ItemStack item(String id, int amount) {
        return content().items().create("burfinal:" + id, amount, other -> Optional.empty()).orElseThrow();
    }

    // --- The book ---

    private static List<ClickEvent> clicks(Component text) {
        var all = new ArrayList<ClickEvent>();
        if (text.clickEvent() != null) {
            all.add(text.clickEvent());
        }
        text.children().forEach(child -> all.addAll(clicks(child)));
        return all;
    }

    private static String target(ClickEvent click) {
        return switch (click.payload()) {
            case ClickEvent.Payload.Text text -> text.value();
            case ClickEvent.Payload.Int number -> String.valueOf(number.integer());
            default -> throw new AssertionError(click);
        };
    }

    private void check(List<Component> pages) {
        assertTrue(pages.size() <= 100, "Minecraft allows 100 pages, but there are " + pages.size());
        for (var page : pages) {
            assertTrue(Pages.lines(page) <= Pages.LINES, Pages.lines(page) + " lines:\n" + Text.plain(page));
            assertFalse(Text.plain(page).isBlank());
        }
    }

    @Test
    void theBookFitsAndItsLinksLeadSomewhere() {
        var pages = guide().book(ayu).pages();
        check(pages);
        for (int i = 0; i < pages.size(); i++) {
            System.out.println("--- " + (i + 1) + "\n" + Text.plain(pages.get(i)));
        }
        var titles = List.of("First steps", "three worlds", "Every boss", "These places", "What happened here", "The story of a land");
        var links = clicks(pages.getFirst());
        assertEquals(titles.size(), links.size());
        for (int i = 0; i < titles.size(); i++) {
            assertEquals(ClickEvent.Action.CHANGE_PAGE, links.get(i).action());
            var page = Text.plain(pages.get(Integer.parseInt(target(links.get(i))) - 1));
            assertTrue(page.startsWith(titles.get(i)) || page.lines().findFirst().orElseThrow().contains(titles.get(i)), titles.get(i) + " is not on\n" + page);
        }
        // Everybody can follow every other link, and every building with a boss is in there.
        var led = new HashSet<String>();
        for (var page : pages.subList(1, pages.size())) {
            for (var click : clicks(page)) {
                assertEquals(ClickEvent.Action.RUN_COMMAND, click.action());
                var command = target(click);
                if (command.startsWith("/burfinal track ")) {
                    led.add("burfinal:" + command.substring(16));
                } else {
                    assertTrue(command.startsWith("/burfinal world "), command);
                }
            }
        }
        assertEquals(content().encounterByStructure().keySet(), led);
        var all = String.join("\n", pages.stream().map(Text::plain).toList());
        assertTrue(all.contains("Null Herald") && all.contains("wanders around here") && all.contains("needs 2 × Rift Shard"), all);
        assertFalse(all.contains("✔"));
        assertFalse(all.contains("<") || all.contains("burfinal:"), all);
    }

    /** Everything is longer when everything is found. */
    @Test
    void theBookFitsForSomebodyWhoKnowsEverything() {
        content().biomes().keySet().forEach(id -> discoveries().visit(ayu, Kind.BIOME, id, 0));
        content().guide().inscriptions().keySet().forEach(id -> discoveries().visit(ayu, Kind.STORY, id, 0));
        content().encounters().keySet().forEach(id -> discoveries().won(ayu.getUniqueId(), id));
        List.of("void_stalker", "glacial_behemoth", "pale_huntress", "ancient_treant", "shardwing").forEach(id -> discoveries().won(ayu.getUniqueId(), "burfinal:" + id));
        var pages = guide().book(ayu).pages();
        check(pages);
        System.out.println(pages.size() + " pages");
        var all = String.join("\n", pages.stream().map(Text::plain).toList());
        assertFalse(all.contains("not found these lands"));
        // Only the links on the cover and to the worlds are not something to defeat.
        assertEquals(6 + 4, all.lines().filter(line -> line.startsWith("» ") && !line.endsWith("✔")).count(), all);
        assertTrue(all.contains("41 of 41"), all);
    }

    /** The texts and the buildings fit to each other. */
    @Test
    void everyStoneAndEveryLandHasAStory() throws Exception {
        var stones = new HashSet<String>();
        for (var blueprint : Blueprints.load().values()) {
            if (!blueprint.markers("relic").isEmpty()) {
                stones.add(blueprint.id());
            }
        }
        assertEquals(stones, content().guide().inscriptions().keySet());
        assertEquals(new HashSet<>(WorldgenKeys.SIGNATURE.stream().map(name -> "burfinal:" + name).toList()), content().guide().stories().keySet());
        for (var quest : content().encounters().values()) {
            for (var item : Quests.needs(quest)) {
                // A key without an owner would be the end of the story.
                assertTrue(item.id().startsWith("minecraft:") || !guide().quests().sources(item.id()).isEmpty(), item.id());
            }
        }
    }

    @Test
    void theGuideIsGivenOnce() {
        hear("Beyond this world there are three others");
        game.run(200);
        assertEquals("", read());
        assertTrue(ayu.getInventory().isEmpty());
        go(0, 0);
        hear("Wanderer's Guide");
        var given = java.util.Arrays.stream(ayu.getInventory().getContents()).filter(item -> Items.idOf(item).filter("burfinal:guide"::equals).isPresent()).toList();
        assertEquals(1, given.size());
        ayu.getInventory().clear();
        ayu.teleport(game.ground(0, 0));
        game.run(40);
        go(5, 5);
        game.run(60);
        assertTrue(ayu.getInventory().isEmpty());
    }

    // --- At a building ---

    private List<String> signs() {
        return world.getEntitiesByClass(TextDisplay.class).stream().map(sign -> Text.plain(sign.text()).replace("\n", " / ")).sorted().toList();
    }

    @Test
    void theTempleSaysWhatItWants() throws Exception {
        var site = build("null_temple", Turn.RIGHT);
        go(100, 0);
        game.run(60);
        assertEquals(List.of(), signs());
        ayu.getInventory().addItem(item("rift_shard", 1));
        read();
        go(0, 0);
        var heard = hear("comes from");
        assertTrue(heard.contains("The Hollow Sovereign sleeps here. Look for the sign Altar"), heard);
        assertTrue(heard.contains("You need 2 × Rift Shard. You have 1."), heard);
        assertTrue(heard.contains("Null Herald (Rift Obelisk)") && heard.contains("Void Stalker (The Void Wastes)"), heard);
        game.run(25);
        assertEquals(List.of("Altar / 2 × Rift Shard / Right-click the stone"), signs());
        var sign = world.getEntitiesByClass(TextDisplay.class).iterator().next();
        var altar = site.markers(world, "altar").getFirst();
        assertTrue(sign.getLocation().distance(altar.getLocation().toCenterLocation()) < 2);
        assertFalse(sign.isPersistent());
        assertTrue(sign.isSeeThrough());

        // It is only said once, and the sign belongs to the moment before the fight.
        game.run(100);
        assertFalse(read().contains("Look for the sign"));
        ayu.getInventory().addItem(item("rift_shard", 1));
        click(altar, item("rift_shard", 2));
        assertTrue(game.until(() -> !game.api().activeEncounters().isEmpty()));
        game.run(40);
        assertEquals(List.of(), signs());
        go(120, 0);
    }

    @Test
    void aPlaceThatWasUsedSaysForHowLongItIsQuiet() throws Exception {
        var site = build("rift_obelisk", Turn.NONE);
        game.<Sites>part("encounters", "sites").progress(site, "encounter/cooldown", System.currentTimeMillis() + 3_600_000);
        go(0, 0);
        hear("was defeated here. The place wakes up again in 59m");
        game.run(25);
        assertTrue(signs().getFirst().startsWith("Altar / Quiet for 59m"), signs().toString());
    }

    @Test
    void nothingIsSaidIfTheOwnerDoesNotWantIt() throws Exception {
        game.close();
        game = new Game(folder -> {
            try {
                var file = folder.resolve("config.yml");
                java.nio.file.Files.writeString(file, java.nio.file.Files.readString(file).replace("invitation: true", "invitation: false").replace("signs: true", "signs: false").replace("give-book: true", "give-book: false")
                        .replace("tracker: true", "tracker: false").replace("travel-for-everyone: true", "travel-for-everyone: false"));
            } catch (java.io.IOException exception) {
                throw new java.io.UncheckedIOException(exception);
            }
        });
        world = game.arena("burfinal:overworld");
        ayu = game.player("Ayu", 0, 0);
        build("null_temple", Turn.NONE);
        game.run(100);
        assertEquals("", read());
        go(0, 0);
        var heard = hear("What to do here");
        game.run(60);
        heard += read();
        assertFalse(heard.contains("sleeps here"), heard);
        assertEquals(List.of(), signs());
        assertTrue(ayu.getInventory().isEmpty());
        var pages = guide().book(ayu).pages();
        check(pages);
        assertEquals(5, clicks(pages.getFirst()).size());
        assertEquals(List.of(), pages.subList(1, pages.size()).stream().flatMap(page -> clicks(page).stream()).toList());
        ayu.performCommand("burfinal track null_temple");
        assertTrue(read().contains("Nobody can be shown the way"));
    }

    @Test
    void anInscriptionIsReadAndKept() throws Exception {
        var site = build("void_gate_ruins", Turn.LEFT);
        go(0, 0);
        assertTrue(game.until(() -> !signs().isEmpty()));
        assertEquals("Inscription / Right-click the stone", signs().getFirst());
        read();
        var stone = site.markers(world, "relic").getFirst();
        click(stone, ItemStack.empty());
        var heard = read();
        assertTrue(heard.contains("[Void Gate Ruins] We closed the gate as soon as he was through."), heard);
        assertTrue(heard.contains("1 of 41"), heard);
        click(stone, ItemStack.empty());
        heard = read();
        assertTrue(heard.contains("We closed the gate") && !heard.contains("New inscription"), heard);
        var pages = guide().book(ayu).pages();
        assertTrue(Text.plain(pages.getLast()).contains("in which direction he had gone"), Text.plain(pages.getLast()));
    }

    // --- The way ---

    @Test
    void anArrowPointsToWhereTheGoalIs() {
        var from = new Location(world, 0, 0, 0, 0, 0);
        // Without turning, players look to the south.
        assertEquals("↑", Tracker.arrow(from, new Location(world, 0, 0, 50)));
        assertEquals("←", Tracker.arrow(from, new Location(world, 50, 0, 0)));
        assertEquals("→", Tracker.arrow(from, new Location(world, -50, 0, 0)));
        assertEquals("↓", Tracker.arrow(from, new Location(world, 0, 0, -50)));
        assertEquals("↗", Tracker.arrow(from, new Location(world, -50, 0, 50)));
        from.setYaw(90);
        assertEquals("↑", Tracker.arrow(from, new Location(world, -50, 0, 0)));
        from.setYaw(-179);
        assertEquals("↑", Tracker.arrow(from, new Location(world, 0, 0, -50)));
    }

    @Test
    void theTrackerLeadsToTheDoor() throws Exception {
        var asked = new ArrayList<Consumer<Optional<Location>>>();
        var tracker = new Tracker(this::content, game.server, game.part("encounters", "sites"), game.part("encounters"), new Tracker.Search() {
            @Override
            public boolean busy() {
                return false;
            }

            @Override
            public void find(Location from, Blueprint structure, int radius, Consumer<Optional<Location>> done) {
                asked.add(done);
            }
        });
        build("null_temple", Turn.NONE);
        assertFalse(tracker.start(ayu, "burfinal:null_temple"));
        assertTrue(read().contains("/burfinal world enter overworld"));
        go(200, 0);
        game.run(30);
        read();
        assertTrue(tracker.start(ayu, "burfinal:null_temple"));
        assertFalse(tracker.start(ayu, "burfinal:null_temple"));
        // One search after another.
        assertFalse(tracker.start(ayu, "burfinal:rift_obelisk"));
        assertTrue(read().contains("You can search again in"));
        assertEquals(1, asked.size());
        asked.getFirst().accept(Optional.of(new Location(world, 8, 0, 8)));
        assertTrue(read().contains("192 blocks away"));
        var bar = new StringBuilder();
        for (int i = 0; i < 20; i++) {
            tracker.tick();
        }
        for (var text = ayu.nextActionBar(); text != null; text = ayu.nextActionBar()) {
            bar.append(Text.plain(text)).append('\n');
        }
        // Its chunk is loaded, so it is the real middle now.
        assertTrue(bar.toString().contains("→ Null Temple 200 blocks"), bar.toString());
        go(0, 0);
        for (int i = 0; i < 20; i++) {
            tracker.tick();
        }
        assertTrue(read().contains("You have reached Null Temple"));
        assertNull(tracker.goal(ayu));

        // Nothing found, and somebody who leaves before the answer.
        var late = game.player("Budi", 0, 0);
        late.teleport(new Location(world, 200, Arena.FLOOR, 0));
        assertTrue(tracker.start(late, "burfinal:null_temple"));
        tracker.forget(late.getUniqueId());
        asked.getLast().accept(Optional.of(new Location(world, 8, 0, 8)));
        assertNull(tracker.goal(late));
        assertTrue(tracker.start(late, "burfinal:rift_obelisk"));
        asked.getLast().accept(Optional.empty());
        assertNull(tracker.goal(late));
    }

    /** The item itself knows where it belongs. */
    @Test
    void aKeyItemShowsTheWay() {
        click(null, item("rift_shard", 1));
        assertTrue(read().contains("Null Temple is in the Overworld"));
        click(null, item("bloom_spore", 1));
        var heard = read();
        assertTrue(heard.contains("Verdant Reliquary") && heard.contains("Spore Cathedral"), heard);
        click(null, item("hollow_sovereign_trophy", 1));
        assertEquals("", read());
    }
}
