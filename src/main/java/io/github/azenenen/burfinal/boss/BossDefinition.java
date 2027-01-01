package io.github.azenenen.burfinal.boss;

import io.github.azenenen.burfinal.ai.AiProfile;
import io.github.azenenen.burfinal.api.BossCategory;
import io.github.azenenen.burfinal.combat.CombatMode;
import io.github.azenenen.burfinal.combat.DamageRules;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.entity.EntityOptions;
import io.github.azenenen.burfinal.phase.Phase;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;

/**
 * A file in {@code bosses/}.
 *
 * @param attributes what the entity gets, without its health
 * @param blowDamage of one blow, also when Minecraft does not calculate it
 * @param skills     everything it can use if a phase does not say anything else
 * @param limit      how many of this boss can be alive on the whole server
 */
public record BossDefinition(String id, Component name, String plainName, String title, BossCategory category, EntityOptions entity, double health,
                             Map<Attribute, Double> attributes, double blowDamage, CombatMode mode, double targetRange, double leash, DamageRules rules,
                             boolean environment, AiProfile ai, Visual visual, List<String> skills, List<Phase> phases, Bar bar, String arena, String rewards,
                             Scaling scaling, int limit, Texts texts) {

    public enum VisualMode { VANILLA, RESOURCE_PACK_MODEL, HYBRID }

    /**
     * @param pack     the ID of a resource pack without which the boss cannot appear, or {@code null}
     * @param withPack the model that replaces everything else while somebody near the boss has the resource pack, or {@code null}
     */
    public record Visual(VisualMode mode, String model, String withPack, String pack, boolean required) {}

    public record Bar(boolean shown, BossBar.Color color, BossBar.Overlay overlay, boolean darkens, boolean fog, double range) {}

    /** What every player after the first one adds. */
    public record Scaling(double health, double damage, int most) {
        public double healthFactor(int players) {
            return 1 + health * Math.clamp(players - 1, 0, most);
        }

        public double damageFactor(int players) {
            return 1 + damage * Math.clamp(players - 1, 0, most);
        }
    }

    public record Texts(Component appears, Component defeated, Component leaves, boolean toServer) {}

    public static BossDefinition read(Node node) {
        var id = node.requiredId("id");
        var plain = node.requiredText("name");
        var entity = EntityOptions.read(node.child("entity"));
        var combat = node.child("combat");
        var mode = combat.option("mode", CombatMode.class, CombatMode.HYBRID);
        var rules = DamageRules.read(combat);
        var ai = AiProfile.read(node.child("ai"), null);
        var attributes = node.child("attributes");
        var health = attributes.requiredNumber("max-health", 1, 100_000_000);
        var damage = attributes.number("attack-damage", 8, 0, 2_048);
        var others = attributes(attributes);
        var category = node.option("category", BossCategory.class, BossCategory.CUSTOM_BOSS);
        var definition = new BossDefinition(id, node.has("display-name") ? node.message("display-name", "") : Component.text(plain), plain, node.text("title", ""), category,
                entity, health, others, damage, mode, combat.number("target-range", 48, 4, 128), combat.number("leash-range", 48, 4, 256), rules,
                combat.flag("environment-damage", false), ai, visual(node.child("visual")), node.ids("skills"), phases(node, ai), bar(node.child("boss-bar"), category),
                node.id("arena"), rewards(node.child("rewards")), scaling(node.child("scaling"), category), node.whole("limit", 5, 1, 100), texts(node.child("messages")));
        var movements = java.util.stream.Stream.concat(java.util.stream.Stream.of(ai), definition.phases().stream().map(Phase::ai).filter(java.util.Objects::nonNull)).map(AiProfile::movement);
        movements.distinct().map(movement -> entity.unsupported(mode, movement)).filter(java.util.Objects::nonNull).findFirst()
                .ifPresent(problem -> node.problem("entity.type", problem));
        combat.reportUnknown();
        node.reportUnknown();
        if (definition.skills().isEmpty() && definition.phases().stream().allMatch(phase -> phase.skills().isEmpty())) {
            node.problem("skills", "is missing");
        }
        return definition;
    }

    private static Map<Attribute, Double> attributes(Node node) {
        var result = new HashMap<Attribute, Double>();
        for (var key : node.keys()) {
            if (key.equals("max-health") || key.equals("attack-damage")) {
                continue;
            }
            var attribute = RegistryAccess.registryAccess().getRegistry(RegistryKey.ATTRIBUTE).get(NamespacedKey.minecraft(key.replace('-', '_')));
            if (attribute == null) {
                node.problem(key, "is not an attribute of Minecraft");
            } else {
                result.put(attribute, node.number(key, 0, -2_048, 2_048));
            }
        }
        return Map.copyOf(result);
    }

    private static Visual visual(Node node) {
        var mode = node.option("mode", VisualMode.class, VisualMode.VANILLA);
        var pack = node.child("resource-pack");
        var visual = new Visual(mode, node.id("model"), node.id("with-pack"), pack.id("pack-id"), pack.flag("required", false));
        pack.reportUnknown();
        node.option("fallback", VisualMode.class, VisualMode.VANILLA);
        if (mode != VisualMode.VANILLA && visual.model() == null) {
            node.problem("model", "is missing");
        }
        node.reportUnknown();
        return visual;
    }

    private static List<Phase> phases(Node node, AiProfile ai) {
        var phases = new ArrayList<Phase>();
        var names = new HashSet<String>();
        for (var child : node.children("phases")) {
            var phase = Phase.read(child, ai);
            if (!names.add(phase.id())) {
                child.problem("id", "is used twice");
            }
            phases.add(phase);
        }
        if (phases.isEmpty()) {
            node.problem("phases", "is missing. A boss needs at least one phase");
            phases.add(new Phase("only", new Phase.Trigger(Phase.Trigger.Type.HEALTH_PERCENT, 100, ""), 0, false, 0, List.of(), false, 1, 1, 1, 1, null, null, "only", List.of()));
        }
        return List.copyOf(phases);
    }

    private static Bar bar(Node node, BossCategory category) {
        var color = switch (category) {
            case MINI_BOSS -> BossBar.Color.WHITE;
            case DUNGEON_BOSS, CUSTOM_BOSS -> BossBar.Color.PURPLE;
            case RAID_BOSS -> BossBar.Color.RED;
            case WORLD_BOSS -> BossBar.Color.YELLOW;
        };
        var bar = new Bar(node.flag("shown", true), node.option("color", BossBar.Color.class, color), node.option("overlay", BossBar.Overlay.class, BossBar.Overlay.PROGRESS),
                node.flag("darken-sky", false), node.flag("fog", false), node.number("range", 64, 8, 256));
        node.reportUnknown();
        return bar;
    }

    private static String rewards(Node node) {
        var table = node.id("table");
        node.reportUnknown();
        return table;
    }

    private static Scaling scaling(Node node, BossCategory category) {
        var health = switch (category) {
            case MINI_BOSS -> 0.5;
            case DUNGEON_BOSS, CUSTOM_BOSS -> 0.6;
            case RAID_BOSS, WORLD_BOSS -> 0.7;
        };
        var scaling = new Scaling(node.number("health-per-player", health, 0, 10), node.number("damage-per-player", 0.04, 0, 2), node.whole("most-players", 12, 0, 200));
        node.reportUnknown();
        return scaling;
    }

    private static Texts texts(Node node) {
        var texts = new Texts(node.message("appears", ""), node.message("defeated", ""), node.message("leaves", ""), node.flag("to-whole-server", false));
        node.reportUnknown();
        return texts;
    }

    /** Every skill that it could ever use. */
    public Set<String> allSkills() {
        var all = new LinkedHashSet<>(skills);
        phases.forEach(phase -> all.addAll(phase.skills()));
        return all;
    }
}
