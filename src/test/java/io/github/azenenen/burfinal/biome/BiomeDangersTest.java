package io.github.azenenen.burfinal.biome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Problem;
import io.github.azenenen.burfinal.integration.Regions;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BiomeDangersTest {

    private Game game;
    private BiomeDangers dangers;
    private PlayerMock ayu;

    @BeforeEach
    void start() {
        game = new Game();
        dangers = game.part("explorer", "dangers");
        ayu = game.player("Ayu", 0, 0);
        ayu.setGameMode(GameMode.SURVIVAL);
        while (ayu.nextMessage() != null) {
            // Whatever was said before the test.
        }
    }

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    private static BiomeDefinition biome(String text) throws InvalidConfigurationException {
        var yaml = new YamlConfiguration();
        yaml.loadFromString("id: burfinal:test\nname: Test\n" + text);
        var problems = new ArrayList<Problem>();
        var biome = BiomeDefinition.read(new Node(yaml, "test.yml", "", problems));
        assertEquals(List.of(), problems);
        return biome;
    }

    private static BiomeDefinition danger(String more) throws InvalidConfigurationException {
        return biome("""
                hazards:
                  - id: cold
                    grace: 10s
                    every: 5s
                    warning: "Careful"
                    effects: [{effect: minecraft:slowness, level: 2, duration: 3s}]
                """ + more.indent(4));
    }

    /** Stays for some time, and counts how often something has happened. */
    private int suffered(Player player, BiomeDefinition biome, int seconds) {
        var times = 0;
        for (int i = 0; i < seconds; i++) {
            dangers.stay(player, biome, 20);
            if (player.hasPotionEffect(PotionEffectType.SLOWNESS)) {
                times++;
                player.removePotionEffect(PotionEffectType.SLOWNESS);
            }
        }
        return times;
    }

    @Test
    void itWarnsBeforeItHurts() throws Exception {
        var cold = danger("");
        assertEquals(0, suffered(ayu, cold, 9));
        assertEquals("Careful", ayu.nextMessage());
        assertEquals(1, suffered(ayu, cold, 1));
        assertEquals(2, suffered(ayu, cold, 10), "then every five seconds");
        assertEquals(null, ayu.nextMessage(), "one warning is enough");
    }

    @Test
    void leavingEndsIt() throws Exception {
        var cold = danger("");
        suffered(ayu, cold, 9);
        dangers.left(ayu);
        assertEquals(0, suffered(ayu, cold, 9));
    }

    @Test
    void thereIsAlwaysSomethingThatHelps() throws Exception {
        ayu.getInventory().setItemInMainHand(ItemStack.of(Material.TORCH));
        assertEquals(0, suffered(ayu, danger("protection: {held: [TORCH]}"), 60));
        assertTrue(suffered(ayu, danger("protection: {held: [LANTERN]}"), 60) > 0);

        dangers.left(ayu);
        var leather = danger("protection: {armor: [LEATHER_BOOTS, LEATHER_HELMET]}");
        ayu.getInventory().setBoots(ItemStack.of(Material.LEATHER_BOOTS));
        assertTrue(suffered(ayu, leather, 60) > 0, "every piece is needed");
        ayu.getInventory().setHelmet(ItemStack.of(Material.LEATHER_HELMET));
        suffered(ayu, leather, 1);
        assertEquals(0, suffered(ayu, leather, 60));

        dangers.left(ayu);
        var metal = danger("protection: {without-armor: [IRON]}");
        assertEquals(0, suffered(ayu, metal, 60));
        ayu.getInventory().setLeggings(ItemStack.of(Material.IRON_LEGGINGS));
        assertTrue(suffered(ayu, metal, 60) > 0);

        dangers.left(ayu);
        ayu.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 10_000, 0));
        assertEquals(0, suffered(ayu, danger("protection: {effects: [minecraft:fire_resistance]}"), 60));

        dangers.left(ayu);
        var fire = danger("protection: {near: [CAMPFIRE], near-distance: 3}");
        assertTrue(suffered(ayu, fire, 60) > 0);
        ayu.getLocation().add(3, 0, 0).getBlock().setType(Material.CAMPFIRE);
        suffered(ayu, fire, 1);
        assertEquals(0, suffered(ayu, fire, 60));

        dangers.left(ayu);
        var roof = danger("protection: {roof: true}");
        assertTrue(suffered(ayu, roof, 60) > 0);
        ayu.getLocation().add(0, 5, 0).getBlock().setType(Material.STONE);
        suffered(ayu, roof, 1);
        assertEquals(0, suffered(ayu, roof, 60));
    }

    @Test
    void timeAndWeatherCount() throws Exception {
        var night = danger("when: {time: NIGHT}");
        game.world.setTime(6_000);
        assertEquals(0, suffered(ayu, night, 60));
        game.world.setTime(18_000);
        assertTrue(suffered(ayu, night, 60) > 0);
        var storm = danger("when: {dimension-weather: STORM}");
        dangers.left(ayu);
        game.world.setStorm(false);
        assertEquals(0, suffered(ayu, storm, 60));
        game.world.setStorm(true);
        assertTrue(suffered(ayu, storm, 60) > 0);
    }

    @Test
    void whoOnlyBuildsIsSafe() throws Exception {
        ayu.setGameMode(GameMode.CREATIVE);
        assertEquals(0, suffered(ayu, danger(""), 60));
        ayu.setGameMode(GameMode.SURVIVAL);
        dangers.regions(new Regions() {
            @Override
            public boolean allowsBosses(Location location) {
                return true;
            }

            @Override
            public boolean allowsBlocks(Location location) {
                return true;
            }

            @Override
            public boolean allowsHazards(Player player) {
                return false;
            }
        });
        assertEquals(0, suffered(ayu, danger(""), 60));
    }

    @Test
    void bossesInTheOpenAreRareAndFair() throws Exception {
        var home = biome("""
                roaming-bosses:
                  - {boss: burfinal:null_herald, chance: 1, every: 20s, after-entering: 60s, cooldown: 1h, distance: "10-20", limit: 1}
                """);
        for (int i = 0; i < 59; i++) {
            dangers.stay(ayu, home, 20);
        }
        assertEquals(0, game.api().activeEncounters().size(), "not when somebody only passes by");
        // The arena of the test has no biomes of BurFinal, so nothing may appear outside of the biome.
        for (int i = 0; i < 60; i++) {
            dangers.stay(ayu, home, 20);
        }
        assertEquals(0, game.api().activeEncounters().size());

        // The same with the biome that is really there.
        var here = game.world.getBiome(ayu.getLocation()).getKey().asString();
        var real = new BiomeDefinition(here, "Here", "OVERWORLD", false, home.discovery(), 0, List.of(), home.roaming(), null, List.of());
        for (int i = 0; i < 62; i++) {
            dangers.stay(ayu, real, 20);
        }
        assertEquals(1, game.api().activeEncounters().size());
        game.run(100);
        assertEquals(1, game.api().activeBosses().size());
        var boss = game.world.getLivingEntities().stream().filter(one -> !(one instanceof Player)).findFirst().orElse(null);
        assertNotNull(boss);
        assertTrue(boss.getLocation().distance(ayu.getLocation()) >= 7, "not right behind somebody");
        for (var fight : List.copyOf(game.api().activeEncounters())) {
            assertTrue(game.api().cancelEncounter(fight.id()));
        }
        game.run(5);
        for (int i = 0; i < 200; i++) {
            dangers.stay(ayu, real, 20);
        }
        assertEquals(0, game.api().activeEncounters().size(), "the cooldown holds");
        assertFalse(home.roaming().isEmpty());
    }
}
