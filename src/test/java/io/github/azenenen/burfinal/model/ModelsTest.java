package io.github.azenenen.burfinal.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Problem;
import io.github.azenenen.burfinal.entity.EntityFactory;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent.Status;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Who sees which parts of a boss, and what is left of them. */
class ModelsTest {

    /** Its heart and shoulders have models in the resource pack. */
    private static final String GOLEM = "burfinal:prism_golem";

    /** A creature without anything on it, unless somebody has the resource pack. */
    private static final String HUNTRESS = "burfinal:pale_huntress";

    private static void write(Path folder, String file, String text) {
        try {
            Files.writeString(folder.resolve(file), text);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static Game withPack() {
        return new Game(folder -> write(folder, "resourcepacks/packs.yml", """
                burfinal:visuals:
                  policy: OPTIONAL
                  version: 2
                  url: "https://example.org/pack.zip"
                  sha1: "da39a3ee5e6b4b0d3255bfef95601890afd80709"
                """));
    }

    private static UUID pack(Game game) {
        ResourcePacks packs = game.part("models", "packs");
        return packs.uuid(content(game).packs().get("burfinal:visuals"));
    }

    private static Content content(Game game) {
        return game.<Supplier<Content>>part("models", "content").get();
    }

    private static void answer(Game game, Player player, UUID pack, Status status) {
        game.server.getPluginManager().callEvent(new PlayerResourcePackStatusEvent(player, pack, status));
    }

    private static Mob body(Game game) {
        return (Mob) game.world.getLivingEntities().stream().filter(entity -> EntityFactory.owned(entity) && entity.getType() == org.bukkit.entity.EntityType.STRAY).findFirst().orElseThrow();
    }

    private static List<ItemDisplay> parts(Game game) {
        return List.copyOf(game.world.getEntitiesByClass(ItemDisplay.class));
    }

    private static List<ModelInstance.Shown> shown(Game game) {
        return active(game).iterator().next().parts();
    }

    /** Skills also show items, for example what is thrown, so not every item belongs to a model. */
    private static Set<ModelInstance> active(Game game) {
        return game.part("models", "active");
    }

    private static long seen(Game game, Player player, boolean custom) {
        return shown(game).stream().filter(one -> one.custom() == custom && player.canSee(one.display())).count();
    }

    @Test
    void everybodySeesWhatTheirClientCanShow() throws Exception {
        try (var game = withPack()) {
            var ayu = game.player("Ayu", 5, 0);
            var budi = game.player("Budi", -5, 0);
            var fight = game.api().spawnBoss(GOLEM, game.ground(0, 0));
            game.run(10);
            var all = parts(game).size();
            assertEquals(3, shown(game).stream().filter(ModelInstance.Shown::custom).count(), "one heart and two shoulders");
            assertEquals(0, seen(game, ayu, true));
            assertEquals(all - 3, seen(game, ayu, false));

            game.server.getPluginManager().callEvent(new PlayerResourcePackStatusEvent(ayu, pack(game), Status.ACCEPTED));
            game.server.getPluginManager().callEvent(new PlayerResourcePackStatusEvent(ayu, pack(game), Status.DOWNLOADED));
            assertEquals(0, seen(game, ayu, true), "downloaded does not mean that it is used");
            game.server.getPluginManager().callEvent(new PlayerResourcePackStatusEvent(ayu, pack(game), Status.SUCCESSFULLY_LOADED));
            assertEquals(3, seen(game, ayu, true));
            assertEquals(all - 6, seen(game, ayu, false), "nothing is there twice");

            game.server.getPluginManager().callEvent(new PlayerResourcePackStatusEvent(budi, pack(game), Status.DECLINED));
            assertEquals(0, seen(game, budi, true));
            assertEquals(all - 3, seen(game, budi, false));
            assertEquals(List.of(), game.complaints());

            // Both can fight, whatever they see.
            var body = game.api().activeBosses().iterator().next();
            assertNotNull(body);
            game.server.getPluginManager().callEvent(new PlayerResourcePackStatusEvent(ayu, pack(game), Status.FAILED_RELOAD));
            assertEquals(0, seen(game, ayu, true));
            assertEquals(1, game.complaints().size(), "the owner has to know");

            // A pack of another plugin says nothing about ours.
            game.server.getPluginManager().callEvent(new PlayerResourcePackStatusEvent(budi, UUID.randomUUID(), Status.SUCCESSFULLY_LOADED));
            assertEquals(0, seen(game, budi, true));

            assertTrue(game.api().cancelEncounter(fight.id()));
            game.run(5);
            assertEquals(List.of(), parts(game));
        }
    }

    /** Parts for some players are hidden from everybody at first, also from those who are not there yet. */
    @Test
    void whoeverComesLaterSeesTheWholeBoss() throws Exception {
        try (var game = withPack()) {
            game.player("Ayu", 5, 0);
            game.api().spawnBoss(GOLEM, game.ground(0, 0));
            game.run(10);
            var budi = game.player("Budi", -5, 0);
            assertEquals(parts(game).size() - 3, seen(game, budi, false));

            var citra = game.player("Citra", 0, 5);
            citra.teleport(new Location(game.arena("elsewhere"), 0, 70, 0));
            answer(game, citra, pack(game), Status.SUCCESSFULLY_LOADED);
            assertEquals(0, seen(game, citra, true), "in another world nothing is shown");
            citra.teleport(game.ground(3, 3));
            assertEquals(3, seen(game, citra, true));
            assertEquals(parts(game).size() - 6, seen(game, citra, false));
        }
    }

    /** Without the pack everything stays as it is. As soon as somebody has it, the model takes the place of the creature. */
    @Test
    void aBossChangesWhenSomebodyComesWhoCanSeeItsModel() throws Exception {
        try (var game = withPack()) {
            var ayu = game.player("Ayu", 5, 0);
            var budi = game.player("Budi", -5, 0);
            game.api().spawnBoss(HUNTRESS, game.ground(0, 0));
            game.run(45);
            var body = body(game);
            assertEquals(0, active(game).size());
            assertFalse(body.isInvisible());
            assertEquals(Material.BOW, body.getEquipment().getItemInMainHand().getType());

            // Too far away to see anything.
            ayu.teleport(game.ground(300, 0));
            answer(game, ayu, pack(game), Status.SUCCESSFULLY_LOADED);
            game.run(45);
            assertEquals(0, active(game).size());

            ayu.teleport(game.ground(5, 0));
            game.run(25);
            assertTrue(body.isValid(), "it is still the same fight");
            assertTrue(body.isInvisible());
            var custom = shown(game).stream().filter(ModelInstance.Shown::custom).count();
            assertTrue(custom > 8, custom + " parts");
            assertEquals(custom, seen(game, ayu, true));
            assertEquals(0, seen(game, budi, true));
            assertTrue(seen(game, budi, false) > 5, "blocks for those without the pack");

            // What it wears still protects it, and it can still shoot.
            assertEquals(Material.BOW, body.getEquipment().getItemInMainHand().getType());
            assertEquals(Material.LEATHER_CHESTPLATE, body.getEquipment().getChestplate().getType());

            // Nothing changes back during a fight.
            answer(game, ayu, pack(game), Status.DECLINED);
            game.run(45);
            assertTrue(body.isInvisible());
            assertEquals(0, seen(game, ayu, true));
            assertTrue(seen(game, ayu, false) > 5);
            assertEquals(List.of(), game.complaints());
            game.stop();
            assertEquals(List.of(), parts(game));
        }
    }

    /** Each of them, with all its animations and phases. */
    @Test
    void everyLookFitsOnItsBoss() throws Exception {
        try (var game = withPack()) {
            var ayu = game.player("Ayu", 5, 0);
            answer(game, ayu, pack(game), Status.SUCCESSFULLY_LOADED);
            var dressed = content(game).bosses().values().stream().filter(boss -> boss.visual().withPack() != null).toList();
            assertEquals(52, dressed.size());
            for (var boss : dressed) {
                var fight = game.api().spawnBoss(boss.id(), game.ground(0, 0));
                game.run(3);
                var model = active(game).iterator().next();
                assertEquals(boss.visual().withPack(), model.definition().id());
                assertTrue(parts(game).size() <= content(game).settings().limits().modelParts(), boss.id() + " " + parts(game).size());
                assertEquals(ModelDefinition.KNOWN, model.definition().animations().keySet(), boss.id());
                for (var phase : boss.phases()) {
                    model.state(phase.state());
                    game.run(2);
                    assertTrue(visible(model, true) >= 5, boss.id() + " " + phase.id());
                    assertTrue(visible(model, false) >= 4, boss.id() + " " + phase.id() + " without the pack");
                }
                for (var name : ModelDefinition.KNOWN) {
                    model.play(name);
                    game.run(6);
                }
                for (var part : model.displays()) {
                    assertTrue(part.getTransformation().getTranslation().isFinite() && part.getTransformation().getScale().isFinite(), boss.id());
                }
                assertTrue(game.api().cancelEncounter(fight.id()), boss.id());
                game.run(3);
                assertEquals(List.of(), parts(game), boss.id());
            }
            assertEquals(List.of(), game.complaints());
        }
    }

    private static long visible(ModelInstance model, boolean custom) {
        return model.parts().stream().filter(one -> one.custom() == custom && one.display().getTransformation().getScale().length() > 0.01).count();
    }

    /** The owner gives the pack to ResourcePackManager, which makes one file for all plugins. */
    @Test
    void aMergedPackCountsIfOursIsInIt() throws Exception {
        try (var game = new Game()) {
            ResourcePacks packs = game.part("models", "packs");
            var merged = game.plugin.getDataPath().resolveSibling(ResourcePacks.MERGED_FILE);
            var ayu = game.player("Ayu", 5, 0);
            answer(game, ayu, ResourcePacks.MERGED_ID, Status.SUCCESSFULLY_LOADED);
            assertFalse(packs.has(ayu, "burfinal:visuals", 1), "there is no such file");
            Files.createDirectories(merged.getParent());
            zip(merged, "assets/burenchant/font/menu.json", "assets/burfinal/items/prism_core.json");
            answer(game, ayu, ResourcePacks.MERGED_ID, Status.SUCCESSFULLY_LOADED);
            assertFalse(packs.has(ayu, "burfinal:visuals", 1), "an older one without the models of all bosses");
            zip(merged, "assets/burenchant/font/menu.json", "assets/burfinal/items/pack_version_2.json");
            answer(game, ayu, ResourcePacks.MERGED_ID, Status.SUCCESSFULLY_LOADED);
            assertTrue(packs.has(ayu, "burfinal:visuals", 2));
            assertFalse(packs.has(ayu, "burfinal:visuals", 3));
            assertEquals(1, packs.users(List.of(ayu)));
            assertEquals(0, packs.users(List.of(game.player("Budi", 5, 0))));
            answer(game, ayu, ResourcePacks.MERGED_ID, Status.DISCARDED);
            assertFalse(packs.has(ayu, "burfinal:visuals", 1));
            assertEquals(List.of(), game.complaints());
            Files.delete(merged);
        }
    }

    private static void zip(Path file, String... names) throws IOException {
        try (var zip = new ZipOutputStream(Files.newOutputStream(file))) {
            for (var name : names) {
                zip.putNextEntry(new ZipEntry(name));
                zip.closeEntry();
            }
        }
    }

    @Test
    void theOwnerFindsThePackInThePluginFolder() throws Exception {
        try (var game = new Game(folder -> write(folder, "resourcepacks/packs.yml", "burfinal:visuals: {policy: OPTIONAL, version: 2, url: \"https://example.org/pack.zip\"}\n"))) {
            var file = game.plugin.getDataPath().resolve(ResourcePacks.FILE);
            var hash = Files.readString(Path.of("build/libs/BurFinal-ResourcePack.sha1")).trim();
            assertEquals(hash, java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(file))));
            // Without a SHA-1 in the settings it is the one of this file.
            assertEquals(UUID.nameUUIDFromBytes(("burfinal:visuals/2/" + hash).getBytes(java.nio.charset.StandardCharsets.UTF_8)), pack(game));
            assertEquals(List.of(), game.complaints());
        }
    }

    @Test
    void somethingElseCanSendThePackToEverybody() throws Exception {
        try (var game = new Game(folder -> write(folder, "resourcepacks/packs.yml", "burfinal:visuals: {policy: EXTERNAL, version: 2}\n"))) {
            var ayu = game.player("Ayu", 5, 0);
            game.api().spawnBoss(HUNTRESS, game.ground(0, 0));
            game.run(10);
            assertTrue(seen(game, ayu, true) > 8);
            assertEquals(List.of(), game.complaints());
        }
    }

    @Test
    void partsCannotBeTouchedAndAreNotSaved() throws Exception {
        try (var game = new Game()) {
            game.player("Ayu", 5, 0);
            game.api().spawnBoss(GOLEM, game.ground(0, 0));
            game.run(10);
            assertFalse(parts(game).isEmpty());
            for (var part : parts(game)) {
                assertFalse(part.isPersistent());
                // Blocks in item frames are only half as large, so everything would have gaps.
                assertEquals(ItemDisplay.ItemDisplayTransform.NONE, part.getItemDisplayTransform());
            }
            game.stop();
            assertEquals(List.of(), parts(game));
        }
    }

    /** Whatever is wrong with a model, the boss is there and can be fought. */
    @Test
    void withoutItsModelABossLooksLikeItsCreature() throws Exception {
        try (var game = new Game(folder -> {
            try {
                var config = Files.readString(folder.resolve("config.yml"));
                assertTrue(config.contains("model-parts"), config);
                write(folder, "config.yml", config.replaceFirst("(model-parts[a-z-]*): \\d+", "$1: 2"));
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        })) {
            game.player("Ayu", 5, 0);
            game.api().spawnBoss(GOLEM, game.ground(0, 0));
            game.run(10);
            assertEquals(1, game.api().activeBosses().size());
            assertEquals(List.of(), parts(game));
            assertTrue(game.world.getLivingEntities().stream().noneMatch(org.bukkit.entity.LivingEntity::isInvisible));
            assertTrue(game.complaints().stream().anyMatch(line -> line.toString().contains("looks like its creature")), game.complaints().toString());
        }
    }

    private static List<String> mistakes(String text) throws InvalidConfigurationException {
        var yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        var problems = new ArrayList<Problem>();
        ModelDefinition.read(new Node(yaml, "model.yml", "", problems));
        return problems.stream().map(Problem::toString).toList();
    }

    @Test
    void mistakesInTheFileAreFound() throws InvalidConfigurationException {
        // Only a server knows which items exist.
        try (var game = new Game()) {
            assertNotNull(game);
            findMistakes();
        }
    }

    private static void findMistakes() throws InvalidConfigurationException {
        var start = "id: burfinal:test\nparts:\n";
        assertEquals(List.of(), mistakes(start + "  - {id: a, item: minecraft:stone}\n"));
        for (var wrong : List.of(
                "  - {id: a, parent: b, item: minecraft:stone}\n  - {id: b, parent: a, item: minecraft:stone}\n",
                "  - {id: a, parent: a, item: minecraft:stone}\n",
                "  - {id: a, parent: nobody, item: minecraft:stone}\n",
                "  - {id: a, item: minecraft:stone}\n  - {id: a, item: minecraft:stone}\n",
                "  - {id: a}\n",
                "  - {id: a, item: minecraft:does_not_exist}\n",
                "  - {id: a, item: minecraft:stone, scale: [99, 1, 1]}\n",
                "  - {id: a, item: minecraft:stone, position: [0, 99, 0]}\n",
                "  - {id: a, item: minecraft:stone, item-model: burfinal:a}\n",
                "  - {id: a, item: minecraft:stone, itemmodel: burfinal:a}\n",
                "  - {id: a, item: minecraft:stone, without-pack: {scale: [1, 1, 1]}}\n",
                "  - {id: a, item: minecraft:stone}\nanimations:\n  idle: {length: 20t, tracks: {b: [{at: 0t}]}}\n",
                "  - {id: a, item: minecraft:stone}\nanimations:\n  idle: {length: 20t, tracks: {a: [{at: 10t}, {at: 5t}]}}\n")) {
            assertFalse(mistakes(start + wrong).isEmpty(), wrong);
        }
    }

    /** A part follows the one it hangs on, and turns around its pivot. */
    @Test
    void posesAreCombined() {
        var pivot = new org.joml.Vector3f(0, 1, 0);
        var arm = new ModelDefinition.Pose(new org.joml.Vector3f(2, 0, 0), new org.joml.Vector3f(90, 0, 0), new org.joml.Vector3f(1));
        var hand = arm.frame(pivot).mul(new ModelDefinition.Pose(new org.joml.Vector3f(0, -1, 0), new org.joml.Vector3f(), new org.joml.Vector3f(1)).frame(new org.joml.Vector3f()));
        var place = hand.transformPosition(new org.joml.Vector3f());
        // The shoulder is one above the middle, the hand two below the shoulder: after a quarter turn it is behind it.
        assertTrue(place.distance(2, 1, -2) < 1e-5, place.toString());
    }

    private static ModelDefinition.Frame frame(int at, float height) {
        return new ModelDefinition.Frame(at, new ModelDefinition.Pose(new Vector3f(0, height, 0), new Vector3f(), new Vector3f(1)));
    }

    /** A smooth movement goes through all its frames, and has the same speed before and after each of them, also where it starts again. */
    @Test
    void smoothMovementsDoNotStop() {
        var animation = new ModelDefinition.Animation(400, true, false, true, java.util.Map.of("a", List.of(frame(0, 0), frame(100, 1), frame(200, 0), frame(300, -1), frame(400, 0))));
        for (var frame : List.of(0, 100, 200, 300, 400)) {
            assertEquals(Math.sin(frame / 200.0 * Math.PI), animation.at("a", frame).position().y, 1e-4);
        }
        for (int time = 0; time <= 400; time += 10) {
            var pose = animation.at("a", time);
            assertEquals(Math.sin(time / 200.0 * Math.PI), pose.position().y, 0.1, "at " + time);
            assertEquals(1, pose.scale().x, 1e-4);
        }
        var before = animation.at("a", 400).position().y - animation.at("a", 399).position().y;
        var after = animation.at("a", 1).position().y - animation.at("a", 0).position().y;
        assertEquals(before, after, 1e-3);
        // Something that turns around once and goes on.
        var turning = new ModelDefinition.Animation(40, true, false, true, java.util.Map.of("a", List.of(frame(0, 0), frame(20, 180), frame(40, 360))));
        for (int time = 0; time <= 40; time++) {
            assertEquals(time * 9, turning.at("a", time).position().y, 1e-2);
        }
    }
}
