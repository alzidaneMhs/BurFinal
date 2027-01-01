package io.github.azenenen.burfinal.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.akashic.api.AkashicApi;
import io.github.azenenen.burcore.api.BurCoreApi;
import io.github.azenenen.burcore.api.BurKeys;
import io.github.azenenen.burcore.api.damage.DamageContext;
import io.github.azenenen.burcore.api.damage.DamageContributor;
import io.github.azenenen.burcore.api.damage.DamageModifier;
import io.github.azenenen.burcore.api.damage.DamageOperation;
import io.github.azenenen.burcore.api.damage.DamageScene;
import io.github.azenenen.burcore.api.damage.DamageStage;
import io.github.azenenen.burcore.api.integration.IntegrationState;
import io.github.azenenen.burenchant.api.BurEnchantApi;
import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.api.ApiException;
import io.github.azenenen.burfinal.api.BurFinalApi;
import io.github.azenenen.burfinal.combat.DamageTag;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.loot.LootService;
import io.github.azenenen.burpath.api.BurPathApi;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** BurFinal together with the real JARs of the other plugins on a simulated server. */
class EcosystemTest {

    private static final String BOSS = "burfinal:null_herald";
    private Game game;

    private Game start(List<String> plugins, Consumer<Path> prepare) {
        game = new Game(server -> plugins.forEach(name -> OtherPlugin.start(server, name)), prepare);
        return game;
    }

    private Game start(String... plugins) {
        return start(List.of(plugins), folder -> {});
    }

    @AfterEach
    void close() {
        // The simulated players do not have the inventory that some plugins close when they stop.
        List.copyOf(game.server.getOnlinePlayers()).forEach(player -> ((PlayerMock) player).disconnect());
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    private static Consumer<Path> replace(String file, String old, String text) {
        return folder -> {
            try {
                var path = folder.resolve(file);
                var before = Files.readString(path);
                assertTrue(before.contains(old), old + " is not in\n" + before);
                Files.writeString(path, before.replace(old, text));
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        };
    }

    private BurCoreApi core() {
        return game.server.getServicesManager().load(BurCoreApi.class);
    }

    private Map<String, Integrations.Status> statuses() {
        return game.<Integrations>part("integrations").statuses();
    }

    @ParameterizedTest
    @ValueSource(strings = {"BurCore", "BurPath", "BurEnchant", "Akashic"})
    void worksWithEveryPluginAlone(String name) {
        start(name);
        statuses().forEach((other, status) -> assertEquals(other.equals(name) ? Integrations.State.WORKS : Integrations.State.NOT_INSTALLED, status.state(), other + " " + status));
    }

    @Test
    void worksWithAllOfThemTogether() {
        start("BurCore", "BurPath", "BurEnchant", "Akashic");
        OtherPlugin.all().forEach(name -> assertEquals(Integrations.State.WORKS, statuses().get(name).state(), name));
        var status = core().integrations().status("BurFinal");
        assertEquals(IntegrationState.AVAILABLE, status.state());
        assertEquals("1.0.0", status.apiVersion().orElseThrow().toString());
        assertEquals(BurFinalApi.API_VERSION, status.apiVersion().orElseThrow().toString());

        game.stop();
        assertEquals(IntegrationState.DISABLED, core().integrations().status("BurFinal").state());
    }

    private static void swing(PlayerMock player, LivingEntity victim, double damage) {
        new PrePlayerAttackEntityEvent(player, victim, true).callEvent();
        victim.damage(damage, player);
    }

    /** A player with a Path, a weapon and an enchantment, as far as the plugins are there. */
    private PlayerMock fighter() {
        var player = game.player("Ayu", 3, 0);
        player.setOp(true);
        var services = game.server.getServicesManager();
        var path = services.load(BurPathApi.class);
        if (path != null) {
            for (int i = 0; i < 100 && path.profile(player).filter(profile -> profile.pathId().equals("sun")).isEmpty(); i++) {
                if (i % 20 == 0) {
                    game.server.dispatchCommand(game.server.getConsoleSender(), "burpath admin setpath Ayu sun");
                }
                game.until(() -> path.profile(player).filter(profile -> profile.pathId().equals("sun")).isPresent());
            }
            assertEquals("sun", path.profile(player).orElseThrow().pathId());
        }
        var item = Optional.ofNullable(services.load(AkashicApi.class)).flatMap(api -> api.createWeapon(BurKeys.parse("akashic:echo_saber")))
                .orElse(new ItemStack(Material.DIAMOND_SWORD));
        var enchant = services.load(BurEnchantApi.class);
        player.getInventory().setItemInMainHand(enchant == null ? item : enchant.apply(item, BurKeys.parse("burenchant:lifesteal"), 1).orElseThrow());
        return player;
    }

    private LivingEntity boss() {
        try {
            game.api().spawnBoss(BOSS, game.ground(0, 0));
        } catch (ApiException exception) {
            throw new AssertionError(exception);
        }
        assertTrue(game.until(() -> !game.api().activeBosses().isEmpty()));
        game.run(80);
        return (LivingEntity) game.server.getEntity(game.api().activeBosses().iterator().next().entity());
    }

    private double health() {
        return game.api().activeBosses().iterator().next().health();
    }

    /** What the boss takes from the sum of everything does not depend on who calculates it. */
    @Test
    void theDefenseOfABossCountsOnceWithAndWithoutBurCore() {
        var results = new ArrayList<Double>();
        var factors = replace("bosses/mini/null_herald.yml", "damage-cap: {enabled: true, ",
                "factors: {burpath:sun: 0.5, akashic:echo_saber: 1.5, burenchant:lifesteal: 0.8}\n  damage-cap: {enabled: false, ");
        for (var plugins : List.of(List.of("BurPath", "BurEnchant", "Akashic"), List.of("BurCore", "BurPath", "BurEnchant", "Akashic"))) {
            start(plugins, factors);
            var player = fighter();
            var entity = boss();
            var before = health();
            swing(player, entity, 20);
            results.add(before - health());
            System.out.println(plugins + ": " + before + " -> " + health());
            if (results.size() < 2) {
                close();
            }
        }
        assertTrue(results.getFirst() > 0);
        assertEquals(results.getFirst(), results.getLast(), 1e-6);
    }

    /** Another plugin that makes every hit one and a half times as strong. */
    private void strong() {
        core().damage().register(MockBukkit.createMockPlugin("Other"), new DamageContributor() {
            @Override
            public DamageStage stage() {
                return DamageStage.PLAYER;
            }

            @Override
            public Collection<DamageModifier> modifiers(DamageScene scene, DamageContext context) {
                return List.of(DamageModifier.of(BurKeys.parse("other:strong"), DamageOperation.MULTIPLY_TOTAL, 0.5));
            }
        });
    }

    /** The numbers themselves, without plugins that change them. */
    @Test
    void aFactorAndAModifierOfAnotherPluginAreMultiplied() {
        start(List.of("BurCore"), replace("bosses/mini/null_herald.yml", "damage-cap: {enabled: true, ", "damage-cap: {enabled: false, "));
        var player = fighter();
        var entity = boss();
        var before = health();
        swing(player, entity, 20);
        var plain = before - health();

        strong();
        before = health();
        swing(player, entity, 20);
        assertEquals(plain * 1.5, before - health(), 1e-6);

        // BurCore stops while the fight goes on.
        game.server.getPluginManager().disablePlugin(game.server.getPluginManager().getPlugin("BurCore"));
        before = health();
        swing(player, entity, 20);
        assertEquals(plain, before - health(), 1e-6);
        assertEquals(Integrations.State.NOT_INSTALLED, statuses().get("BurCore").state());
    }

    /** Every plugin learns which boss a hit belongs to, and what kind of skill it was. */
    @Test
    void burCoreKnowsTheBossAndTheSkill() {
        start("BurCore");
        var hits = new ArrayList<DamageContext>();
        var received = new ArrayList<DamageContext>();
        core().damage().register(MockBukkit.createMockPlugin("Observer"), new DamageContributor() {
            @Override
            public DamageStage stage() {
                return DamageStage.TARGET;
            }

            @Override
            public Collection<DamageModifier> modifiers(DamageScene scene, DamageContext context) {
                if (scene.victim() instanceof Player) {
                    received.add(context);
                } else {
                    hits.add(context);
                }
                return List.of();
            }
        });
        var player = fighter();
        var entity = boss();
        hits.clear();
        swing(player, entity, 5);
        assertEquals(Optional.of(BurKeys.parse(BOSS)), hits.getFirst().boss());

        for (int i = 0; i < 1200 && received.isEmpty(); i++) {
            player.setHealth(20);
            game.run(1);
        }
        var skill = received.getFirst();
        assertEquals(Optional.of(BurKeys.parse(BOSS)), skill.boss());
        assertFalse(skill.tags().isEmpty());
    }

    /** Some enchantments hit back at once, while the skill is still being dealt. That answer is not part of the skill. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void hittingBackDuringASkillIsNotPartOfTheSkill(boolean withBurCore) {
        start(withBurCore ? List.of("BurCore") : List.of(), replace("bosses/mini/null_herald.yml", "damage-cap: {enabled: true, ", "damage-cap: {enabled: false, "));
        var player = fighter();
        try {
            game.api().spawnBoss(BOSS, game.ground(0, 0));
        } catch (ApiException exception) {
            throw new AssertionError(exception);
        }
        assertTrue(game.until(() -> !game.api().activeBosses().isEmpty()));
        var entity = (LivingEntity) game.server.getEntity(game.api().activeBosses().iterator().next().entity());
        var fights = game.<Encounters>part("encounters").listener();
        var answers = new ArrayList<Double>();
        game.server.getPluginManager().registerEvents(new Listener() {
            @EventHandler(ignoreCancelled = true)
            public void onDamage(EntityDamageEvent event) {
                // The boss resists half of this kind, but nothing of a blow.
                if (event.getEntity().equals(player) && fights.dealing() != null && fights.dealing().tags().contains(DamageTag.VOID)) {
                    var before = health();
                    entity.setNoDamageTicks(0);
                    entity.damage(20, player);
                    answers.add(before - health());
                }
            }
        }, MockBukkit.createMockPlugin("Reflecting"));
        for (int i = 0; i < 1200 && answers.isEmpty(); i++) {
            player.setHealth(20);
            player.teleport(game.ground(6, 0));
            game.run(1);
        }
        assertEquals(20, answers.getFirst(), 1e-6);
    }

    @Test
    void anIntegrationCanBeTurnedOff() {
        start(List.of("BurCore", "BurPath"), replace("config.yml", "  burcore: true", "  burcore: false"));
        assertEquals(Integrations.State.TURNED_OFF, statuses().get("BurCore").state());
        var player = fighter();
        var entity = boss();
        var before = health();
        swing(player, entity, 5);
        assertTrue(health() < before);
    }

    /** Akashic and BurEnchant create their items themselves, so they are real ones. */
    @Test
    void itemsOfOtherPlugins() {
        start("BurEnchant", "Akashic");
        var integrations = game.<Integrations>part("integrations");
        var weapon = integrations.item("akashic:echo_saber").orElseThrow();
        assertEquals(Optional.of(BurKeys.parse("akashic:echo_saber")), game.server.getServicesManager().load(AkashicApi.class).weaponOn(weapon));
        assertEquals(Material.ENCHANTED_BOOK, integrations.item("burenchant:lifesteal/1").orElseThrow().getType());
        for (var wrong : List.of("akashic:nothing", "burenchant:nothing/1", "burenchant:lifesteal", "burenchant:lifesteal/900", "minecraft:stone")) {
            assertTrue(integrations.item(wrong).isEmpty(), wrong);
        }
    }

    /** What the default chests hold: books of the rarities that BurEnchant itself puts into chests, and better ones in better structures. */
    @Test
    void chestsHaveBooksOfBurEnchant() {
        start("BurEnchant");
        var api = game.server.getServicesManager().load(BurEnchantApi.class);
        var loot = game.<LootService>part("loot");
        var profiles = game.<Content>part("content").lootProfiles();
        var allowed = Map.of("common", Set.of("COMMON", "RARE"), "uncommon", Set.of("COMMON", "RARE", "EPIC"), "rare", Set.of("COMMON", "RARE", "EPIC"),
                "epic", Set.of("RARE", "EPIC", "SAINT"), "legendary", Set.of("RARE", "EPIC", "SAINT"), "mythic", Set.of("EPIC", "SAINT"));
        var chances = Map.of("common", 0.30, "uncommon", 0.45, "rare", 0.60, "epic", 0.75, "legendary", 0.90, "mythic", 1.0);
        for (var tier : List.of("common", "uncommon", "rare", "epic", "legendary", "mythic")) {
            var seen = new HashSet<String>();
            var different = new HashSet<NamespacedKey>();
            var with = 0;
            for (int chest = 0; chest < 3_000; chest++) {
                var found = false;
                for (var item : loot.roll(profiles.get("burfinal:ruin_" + tier))) {
                    for (var enchantment : api.enchantmentsOn(item).entrySet()) {
                        var info = api.enchantment(enchantment.getKey()).orElseThrow();
                        assertEquals(Material.ENCHANTED_BOOK, item.getType());
                        assertTrue(enchantment.getValue() >= 1 && enchantment.getValue() <= info.maxLevel(), info + " " + enchantment.getValue());
                        seen.add(info.rarity());
                        different.add(info.id());
                        found = true;
                    }
                }
                with += found ? 1 : 0;
            }
            var share = with / 3_000.0;
            System.out.printf("BOOKS %s: in %.1f%% of the chests, %d different ones%n", tier, share * 100, different.size());
            assertEquals(allowed.get(tier), seen, tier);
            assertTrue(different.size() >= 20, tier + " " + different);
            // This many chests are one point off at most, four times out of five. Four points never happen.
            assertEquals(chances.get(tier), share, 0.04, tier);
        }
    }

    /** What the owner of the server writes into config.yml counts. */
    @Test
    void theChanceOfBooksCanBeChanged() {
        start(List.of("BurEnchant"), replace("config.yml", "common: 30\n    uncommon: 45\n    rare: 60", "common: 0\n    uncommon: 100\n    rare: 60"));
        var loot = game.<LootService>part("loot");
        var profiles = game.<Content>part("content").lootProfiles();
        for (int chest = 0; chest < 300; chest++) {
            assertEquals(0, books(loot.roll(profiles.get("burfinal:ruin_common"))));
            assertEquals(1, books(loot.roll(profiles.get("burfinal:ruin_uncommon"))));
        }
    }

    private int books(List<ItemStack> items) {
        var api = game.server.getServicesManager().load(BurEnchantApi.class);
        return (int) items.stream().filter(item -> !api.enchantmentsOn(item).isEmpty()).count();
    }

    @Test
    void chestsAreJustAsFullWithoutBurEnchant() {
        start();
        var loot = game.<LootService>part("loot");
        var profile = game.<Content>part("content").lootProfiles().get("burfinal:ruin_mythic");
        for (int chest = 0; chest < 1_000; chest++) {
            var items = loot.roll(profile);
            assertTrue(items.size() >= 8 && items.stream().noneMatch(ItemStack::isEmpty), items.toString());
        }
    }

    @Test
    void aRandomBookCanHaveAFixedLevel() {
        start("BurEnchant");
        var api = game.server.getServicesManager().load(BurEnchantApi.class);
        var integrations = game.<Integrations>part("integrations");
        for (int i = 0; i < 200; i++) {
            var enchantment = api.enchantmentsOn(integrations.item("burenchant:random/2/COMMON").orElseThrow()).entrySet().iterator().next();
            var info = api.enchantment(enchantment.getKey()).orElseThrow();
            assertEquals("COMMON", info.rarity());
            assertEquals(Math.min(2, info.maxLevel()), enchantment.getValue());
        }
        assertTrue(integrations.item("burenchant:random/0/NOTHING").isEmpty());
        assertTrue(integrations.item("burenchant:random/0").isPresent());
    }

    /** Some servers start plugins later. The order of the calculation has to stay the same. */
    @Test
    void burCoreCanArriveLater() {
        start(List.of(), replace("bosses/mini/null_herald.yml", "damage-cap: {enabled: true, ", "resistances: {MELEE: 0.5}\n  damage-cap: {enabled: false, "));
        var player = fighter();
        var entity = boss();
        var before = health();
        swing(player, entity, 20);
        var alone = before - health();
        OtherPlugin.start(game.server, "BurCore");
        assertEquals(Integrations.State.WORKS, statuses().get("BurCore").state());
        before = health();
        swing(player, entity, 20);
        assertEquals(alone, before - health(), 1e-6);

        strong();
        before = health();
        swing(player, entity, 20);
        assertEquals(alone * 1.5, before - health(), 1e-6);
    }

    @Test
    void placeholders() {
        start("BurCore");
        var placeholders = game.<Placeholders>part("placeholders");
        var hook = new PlaceholderHook("1", placeholders::written);
        var player = fighter();
        boss();
        placeholders.write();
        assertEquals("1", hook.onRequest(player, "bosses"));
        assertEquals("Null Herald", hook.onRequest(player, "boss"));
        assertEquals("100", hook.onRequest(player, "boss_health_percent"));
        assertEquals("152", hook.onRequest(player, "structures_all"));
        assertEquals("", hook.onRequest(player, "structure"));
        assertEquals("", hook.onRequest(null, "bosses"));
        assertEquals(null, hook.onRequest(player, "password"));
    }
}
