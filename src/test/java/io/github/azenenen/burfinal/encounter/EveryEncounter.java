package io.github.azenenen.burfinal.encounter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.api.EncounterState;
import io.github.azenenen.burfinal.arena.TemporaryBlocks;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.sim.Arena;
import io.github.azenenen.burfinal.structure.Buildings;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.structure.Turn;
import io.github.azenenen.burfinal.util.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Goes into every structure with a boss, does what its fight asks for, and wins. */
abstract class EveryEncounter {

    private Game game;
    private List<PlayerMock> players;
    private final List<String> mistakes = new ArrayList<>();
    private final StringBuilder report = new StringBuilder();

    /** Only the fights of this dimension, so that all three can be tested at the same time. */
    abstract String dimension();

    @Test
    void canBeWon() throws Exception {
        try (var opened = new Game()) {
            game = opened;
            players = List.of(game.player("Ayu", 200, 200), game.player("Budi", 200, 202));
            players.forEach(player -> player.getAttribute(Attribute.MAX_HEALTH).setBaseValue(1000));
            Encounters encounters = game.part("encounters");
            Content content = game.part("content");
            var sites = (Sites) field(encounters, "sites");
            int number = 0;
            for (var definition : content.encounters().values()) {
                var before = mistakes.size();
                try {
                    play(encounters, content, sites, definition, Turn.values()[number % 4], number);
                } catch (RuntimeException exception) {
                    mistakes.add(definition.id() + ": " + exception + " at " + List.of(exception.getStackTrace()).subList(0, 4));
                }
                if (!game.complaints().isEmpty()) {
                    mistakes.add(definition.id() + ": " + game.complaints().getFirst());
                    break;
                }
                report.append(definition.id()).append(mistakes.size() == before ? " fine" : " WRONG").append(System.lineSeparator());
                number++;
            }
        }
        System.out.println(report);
        assertEquals("", String.join("\n", mistakes));
    }

    private static Object field(Object of, String name) throws ReflectiveOperationException {
        var field = of.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(of);
    }

    private void play(Encounters encounters, Content content, Sites sites, EncounterDefinition definition, Turn turn, int number) throws ReflectiveOperationException {
        var structure = content.encounterByStructure().entrySet().stream().filter(entry -> entry.getValue().equals(definition.id())).map(java.util.Map.Entry::getKey).findFirst();
        if (structure.isEmpty()) {
            mistakes.add(definition.id() + " belongs to no structure");
            return;
        }
        var blueprint = sites.blueprints().get(structure.get());
        if (!blueprint.dimension().equals(dimension())) {
            return;
        }
        var world = game.arena("w" + number);
        Buildings.generate(world, blueprint, turn);
        var site = sites.in(world.getChunkAt(0, 0)).getFirst();
        if (!sites.turn(site, world).equals(Optional.of(turn))) {
            mistakes.add(definition.id() + ": was built as " + turn + ", but recognised as " + sites.turn(site, world));
            return;
        }
        for (var player : players) {
            player.getInventory().clear();
            for (var stage : definition.stages()) {
                if (stage.item() != null) {
                    for (int i = 0; i < Math.max(1, stage.count()); i++) {
                        content.items().create(stage.item().id(), stage.item().amount(), id -> Optional.empty()).ifPresent(item -> player.getInventory().addItem(item));
                    }
                }
            }
        }
        // They come in through the entrance, or to the place where it begins.
        var dungeon = content.dungeons().values().stream().filter(one -> one.encounter().equals(definition.id())).findFirst();
        var marker = dungeon.map(one -> one.marker()).filter(name -> !name.isEmpty()).orElse(definition.entry());
        var first = marker.isEmpty() ? List.<Block>of() : site.markers(world, marker);
        if (!marker.isEmpty() && first.isEmpty()) {
            mistakes.add(definition.id() + ": no marker " + marker);
            return;
        }
        gather(first.isEmpty() ? site.center(world) : Buildings.at(first.getFirst()));
        game.until(() -> sites.byId(site.id()).isPresent() && (!definition.trigger().entered() || encounters.at(site).isPresent()));

        var stages = new ArrayList<Integer>();
        Encounter encounter = null;
        for (int tick = 0; tick < 60_000; tick++) {
            encounter = encounter == null ? encounters.at(site).orElse(null) : encounter;
            if (encounter != null && !encounter.state().running()) {
                break;
            }
            for (var player : players) {
                player.setHealth(1000);
                player.setNoDamageTicks(0);
            }
            if (encounter == null) {
                if (tick > 200) {
                    mistakes.add(definition.id() + " did not begin (" + definition.trigger() + ")");
                    return;
                }
                if (definition.trigger().touched()) {
                    var stage = definition.stages().getFirst();
                    var places = site.markers(world, stage.marker());
                    if (places.isEmpty()) {
                        mistakes.add(definition.id() + ": nothing to touch, " + stage.marker());
                        return;
                    }
                    touch(players.getFirst(), places.getFirst());
                }
            } else {
                if (field(encounter, "stage") instanceof StageRun stage && !stages.contains((int) field(stage, "number"))) {
                    stages.add((int) field(stage, "number"));
                }
                if (tick % 8 == 0) {
                    act(encounter);
                }
            }
            game.run(1);
        }
        if (encounter == null || encounter.state() != EncounterState.COMPLETED && encounter.state() != EncounterState.CLEANING_UP || !"".equals(encounter.reason())) {
            mistakes.add(definition.id() + " ended as " + (encounter == null ? "nothing" : encounter.state() + " " + encounter.reason() + " in stage " + encounter.progress()) + ", stages " + stages);
            return;
        }
        for (int i = 0; i < definition.stages().size(); i++) {
            // The first touch may end its stage at once, and gates open at once.
            if (!stages.contains(i) && definition.stages().get(i).type() != Stage.Type.OPEN && (i > 0 || !definition.trigger().touched())) {
                mistakes.add(definition.id() + " only had the stages " + stages + " of " + definition.stages().stream().map(Stage::type).toList());
                break;
            }
        }
        if (!game.until(() -> players.stream().noneMatch(player -> player.getInventory().isEmpty()))) {
            mistakes.add(definition.id() + " gave no reward for " + encounter.contributions());
        }
        game.run(400);
        if (encounters.at(site).isPresent()) {
            mistakes.add(definition.id() + " is never cleaned up");
        }
        if (encounters.cooldown(site) <= 0) {
            mistakes.add(definition.id() + " can be repeated at once");
        }
        // The sign above an altar says for how long it is quiet. It is not a part of the fight.
        var left = world.getEntities().stream().filter(entity -> !(entity instanceof PlayerMock) && !(entity instanceof Item))
                .filter(entity -> !(entity instanceof TextDisplay sign && Text.plain(sign.text()).contains("Quiet for"))).map(entity -> entity.getType().name()).toList();
        if (!left.isEmpty()) {
            mistakes.add(definition.id() + " left " + left);
        }
        // When everybody has gone, the building is as it was.
        var home = new Location(world, 200, Arena.FLOOR, 200);
        gather(home);
        game.run(700);
        for (var gate : site.markers(world, "gate")) {
            if (gate.getType() == Material.AIR) {
                mistakes.add(definition.id() + ": the gate at " + gate.getLocation().toVector() + " stays open");
                break;
            }
        }
        TemporaryBlocks blocks = encounters.blocks();
        if (blocks.size() > 0) {
            mistakes.add(definition.id() + ": " + blocks.size() + " temporary blocks are left");
        }
        game.leave(world);
    }

    private void gather(Location place) {
        for (int i = 0; i < players.size(); i++) {
            players.get(i).teleport(place.clone().add(i * 0.6, 0, 0));
        }
    }

    /** Does what the fight wants right now. */
    @SuppressWarnings("unchecked")
    private void act(Encounter encounter) throws ReflectiveOperationException {
        var stage = (StageRun) field(encounter, "stage");
        var hitter = players.get((int) (Math.random() * players.size()));
        if (stage != null) {
            var places = (List<Block>) field(stage, "places");
            switch (stage.stage().type()) {
                case TOUCH -> {
                    var done = (java.util.Set<Integer>) field(stage, "touched");
                    for (int i = 0; i < places.size(); i++) {
                        if (!done.contains(i)) {
                            gather(Buildings.at(places.get(i)));
                            touch(hitter, places.get(i));
                            break;
                        }
                    }
                }
                case SEQUENCE -> {
                    var order = (List<Integer>) field(stage, "order");
                    var place = places.get(order.get((int) field(stage, "next")));
                    gather(Buildings.at(place));
                    touch(hitter, place);
                }
                case WAVES -> {
                    for (var guard : List.copyOf((List<LivingEntity>) field(stage, "guards"))) {
                        guard.setNoDamageTicks(0);
                        guard.damage(40, hitter);
                    }
                }
                default -> {}
            }
        } else if (encounter.main() != null && encounter.main().present()) {
            gather(encounter.main().entity().getLocation().add(3, 0, 0));
        }
        for (var boss : encounter.bosses()) {
            if (boss.present() && boss.state().alive()) {
                boss.entity().setNoDamageTicks(0);
                boss.entity().damage(boss.maxHealth() / 60, hitter);
            }
        }
    }

    private void touch(PlayerMock player, Block block) {
        new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, player.getInventory().getItemInMainHand(), block, BlockFace.UP, EquipmentSlot.HAND).callEvent();
    }
}
