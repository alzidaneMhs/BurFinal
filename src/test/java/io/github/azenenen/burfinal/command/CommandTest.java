package io.github.azenenen.burfinal.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.sim.Arena;
import io.github.azenenen.burfinal.structure.Buildings;
import io.github.azenenen.burfinal.structure.Blueprints;
import io.github.azenenen.burfinal.structure.Turn;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.MessageTarget;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Every command, as an administrator and as somebody who may not use it. */
class CommandTest {

    private Game game;
    private PlayerMock admin;
    private PlayerMock player;

    @BeforeEach
    void open() {
        game = new Game();
        admin = game.player("Admin", 0, 0);
        admin.setOp(true);
        player = game.player("Ayu", 8, 0);
        // Both are told once that there are other worlds. That is not an answer to a command.
        for (var one : List.of(admin, player)) {
            assertTrue(game.until(() -> read(one).contains("/burfinal guide")));
        }
    }

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    private static String read(MessageTarget target) {
        var lines = new ArrayList<String>();
        for (var line = target.nextComponentMessage(); line != null; line = target.nextComponentMessage()) {
            lines.add(PlainTextComponentSerializer.plainText().serialize(line));
        }
        return String.join("\n", lines);
    }

    /** @return everything that the command has answered */
    private String run(PlayerMock who, String command) {
        read(who);
        who.performCommand(command);
        game.run(5);
        var answer = new StringBuilder(read(who));
        // Some answers come from the database.
        for (int i = 0; i < 40 && answer.isEmpty(); i++) {
            game.run(1);
            sleep();
            answer.append(read(who));
        }
        System.out.println("> " + command + "\n" + answer);
        return answer.toString();
    }

    private static void sleep() {
        try {
            Thread.sleep(5);
        } catch (InterruptedException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void expect(String command, String... parts) {
        var answer = run(admin, command);
        for (var part : parts) {
            assertTrue(answer.toLowerCase(java.util.Locale.ROOT).contains(part.toLowerCase(java.util.Locale.ROOT)), command + " should have said \"" + part + "\", but said:\n" + answer);
        }
    }

    @Test
    void information() {
        expect("burfinal", "/burfinal journal", "/burfinal structure locate");
        expect("burfinal help", "/burfinal reload");
        expect("burfinal status", "0.", "SQLite", "BurCore", "59 bosses");
        expect("burfinal list bosses", "Null Herald");
        expect("burfinal list bosses 4", "Sovereign");
        expect("burfinal list encounters", "astral_forge");
        expect("burfinal list schedules", "falling_star");
        expect("burfinal list active");
        expect("burfinal info null_herald", "Null Herald", "500");
        expect("burfinal structure list", "of 13");
        expect("burfinal structure list nether 2");
        expect("burfinal structure list test:arena");
        expect("structure info rift_obelisk", "null_herald");
        expect("burfinal dungeon list", "Null Temple");
        expect("burfinal biome list", "Void");
        expect("burfinal biome info void_wastes", "void_wastes");
        expect("burfinal loot status");
        expect("burfinal journal");
        expect("burfinal track nothing_like_this", "no such building");
        expect("burfinal track shattered_watchers_tower", "no such building");
        expect("burfinal track null_temple", "Null Temple is in the Overworld of BurFinal");
        expect("burfinal track stop", "not looking for anything");
        expect("burfinal structure repair", "no building");
        expect("burfinal worldgen status");
        expect("burfinal worldgen validate");
        expect("burfinal world create", "level-seed");
        expect("burfinal debug", "off");
    }

    @Test
    void mistakes() {
        expect("burfinal info nobody", "nobody");
        expect("burfinal spawn nobody", "nobody");
        expect("burfinal despawn nobody", "no fight or boss");
        expect("burfinal encounter start nothing", "nothing");
        expect("structure info nothing", "nothing");
        expect("burfinal dungeon reset nothing", "nothing");
        expect("burfinal loot reset nothing", "nothing");
        expect("burfinal give nothing", "nothing");
        expect("structure remove nothing", "nothing");
        expect("burfinal list bosses 99");
        expect("burfinal spawn minecraft:zombie");
    }

    @Test
    void bosses() {
        expect("burfinal spawn null_herald 0 5 0", "null_herald");
        game.run(80);
        expect("burfinal list active", "null_herald");
        assertEquals(1, game.api().activeBosses().size());
        expect("burfinal info " + game.api().activeEncounters().iterator().next().id(), "Null Herald");
        expect("burfinal despawn null_herald");
        game.run(60);
        assertEquals(0, game.api().activeBosses().size());
        expect("burfinal spawn magma_tyrant 0 5 0 test:arena");
        expect("burfinal spawn null_herald 0 5 0");
        expect("burfinal despawn all");
        game.run(60);
        assertEquals(0, game.api().activeEncounters().size());
        expect("burfinal spawn null_herald 0 5000 0");
        assertEquals(0, game.api().activeEncounters().size());
        expect("burfinal encounter start rift_obelisk");
        expect("burfinal encounter stop rift_obelisk");
        expect("burfinal debug on", "every step");
        expect("burfinal debug off", "off");
    }

    @Test
    void items() {
        expect("burfinal give rift_shard 3 Ayu");
        assertEquals(3, player.getInventory().getItem(0).getAmount());
        expect("burfinal give rift_shard");
        assertFalse(admin.getInventory().isEmpty());
        expect("burfinal discover Ayu rift_obelisk", "Ayu");
        assertTrue(game.api().hasDiscovered(player, "burfinal:rift_obelisk"));
    }

    @Test
    void buildings() throws IOException {
        var world = game.arena("place");
        Buildings.generate(world, Blueprints.load().get("burfinal:null_temple"), Turn.BACK);
        admin.teleport(new Location(world, 0, Arena.FLOOR, 0));
        game.run(60);
        expect("structure list test:place", "null_temple");
        expect("burfinal loot status");
        expect("burfinal dungeon enter null_temple");
        expect("burfinal dungeon enter null_temple Ayu");
        expect("burfinal dungeon reset null_temple");
        expect("burfinal loot reset void_epic");
    }

    @Test
    void reading() {
        expect("burfinal reload", "Read 579 files");
        expect("burfinal reload", "Read 579 files");
        expect("burfinal biome reload");
    }

    /** Somebody without permissions sees and changes nothing of the administration. */
    @Test
    void permissions() {
        for (var command : List.of("reload", "status", "debug on", "spawn null_herald 0 5 0", "despawn all", "encounter start rift_obelisk", "give rift_shard", "structure spawn rift_obelisk",
                "structure remove x", "dungeon reset null_temple", "loot reset void_epic", "discover Ayu rift_obelisk", "worldgen validate", "biome reload", "list bosses", "info null_herald",
                "structure locate rift_obelisk", "structure repair")) {
            var answer = run(player, "burfinal " + command);
            assertTrue(answer.isEmpty() || answer.toLowerCase(java.util.Locale.ROOT).contains("unknown") || answer.contains("incorrect") || answer.contains("Incorrect"), command + ": " + answer);
        }
        assertEquals(0, game.api().activeEncounters().size());
        assertTrue(player.getInventory().isEmpty());
        assertFalse(game.api().hasDiscovered(player, "burfinal:rift_obelisk"));
        assertTrue(run(player, "burfinal help").contains("journal"));
        assertFalse(run(player, "burfinal help").contains("reload"));
        // What helps players is there for everybody.
        for (var command : List.of("guide", "track", "world enter", "world leave")) {
            assertTrue(run(player, "burfinal help").contains("/burfinal " + command), command);
        }
        assertTrue(run(player, "burfinal track null_temple").contains("in the Overworld of BurFinal"));
        assertTrue(run(player, "burfinal world enter overworld").contains("not loaded"));
    }
}
