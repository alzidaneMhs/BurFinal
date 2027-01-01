package io.github.azenenen.burfinal.integration;

import io.github.azenenen.burcore.api.BurCoreApi;
import io.github.azenenen.burcore.api.BurKeys;
import io.github.azenenen.burcore.api.damage.DamageContext;
import io.github.azenenen.burcore.api.damage.DamageContributor;
import io.github.azenenen.burcore.api.damage.DamageDetails;
import io.github.azenenen.burcore.api.damage.DamageModifier;
import io.github.azenenen.burcore.api.damage.DamageOperation;
import io.github.azenenen.burcore.api.damage.DamageScene;
import io.github.azenenen.burcore.api.damage.DamageStage;
import io.github.azenenen.burcore.api.damage.DamageTags;
import io.github.azenenen.burcore.api.version.ApiVersion;
import io.github.azenenen.burfinal.api.BurFinalApi;
import io.github.azenenen.burfinal.combat.DamageTag;
import io.github.azenenen.burfinal.encounter.Encounters;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/**
 * Gives BurCore everything that belongs to a boss when somebody is hit. Then BurFinal does not apply it a second time. Only load
 * this class while BurCore runs.
 */
final class BurCoreHook implements DamageContributor {

    private static final Map<String, DamageTag> TAGS = Map.of(DamageTags.MELEE, DamageTag.MELEE, DamageTags.PROJECTILE, DamageTag.PROJECTILE, DamageTags.MAGIC, DamageTag.MAGIC,
            DamageTags.FIRE, DamageTag.FIRE, DamageTags.FROST, DamageTag.FROST, DamageTags.LIGHTNING, DamageTag.LIGHTNING, DamageTags.VOID, DamageTag.VOID,
            DamageTags.ENVIRONMENTAL, DamageTag.ENVIRONMENT);

    private final Encounters encounters;
    private final BooleanSupplier on;
    private final NamespacedKey defense;

    private BurCoreHook(Plugin plugin, Encounters encounters, BooleanSupplier on) {
        this.encounters = encounters;
        this.on = on;
        this.defense = new NamespacedKey(plugin, "boss_defense");
    }

    /**
     * Connects the plugins. {@link BurFinalApi} has to be registered already.
     *
     * @param on whether config.yml allows it at the moment
     * @return the version of the API of BurCore, or {@code null} if it does not fit
     */
    static String connect(Plugin plugin, Encounters encounters, BooleanSupplier on) {
        var core = plugin.getServer().getServicesManager().load(BurCoreApi.class);
        var builtAgainst = ApiVersion.parse(BurCoreApi.API_VERSION);
        if (core == null || !core.version().supports(builtAgainst)) {
            return null;
        }
        core.integrations().announce(plugin, BurFinalApi.class, ApiVersion.parse(BurFinalApi.API_VERSION), builtAgainst);
        core.damage().register(plugin, new BurCoreHook(plugin, encounters, on));
        return core.version().toString();
    }

    @Override
    public DamageStage stage() {
        return DamageStage.TARGET;
    }

    /** Names the boss that is hit, or the one that hits. */
    @Override
    public void describe(DamageScene scene, DamageDetails details) {
        if (!on.getAsBoolean()) {
            return;
        }
        var listener = encounters.listener();
        listener.boss(scene.victim()).or(() -> scene.attacker().flatMap(listener::boss)).ifPresent(boss -> details.boss(BurKeys.parse(boss.definition().id())));
        var skill = listener.dealingTo(scene.victim());
        if (skill != null) {
            skill.tags().forEach(tag -> TAGS.forEach((name, own) -> {
                if (own == tag) {
                    details.tag(name);
                }
            }));
        }
    }

    @Override
    public Collection<DamageModifier> modifiers(DamageScene scene, DamageContext context) {
        if (!on.getAsBoolean()) {
            return List.of();
        }
        var boss = encounters.listener().boss(scene.victim()).orElse(null);
        if (boss == null) {
            return List.of();
        }
        var tags = EnumSet.noneOf(DamageTag.class);
        for (var tag : context.tags()) {
            var own = TAGS.get(tag);
            if (own != null) {
                tags.add(own);
            }
        }
        switch (context.cause()) {
            case ENTITY_EXPLOSION, BLOCK_EXPLOSION -> tags.add(DamageTag.EXPLOSION);
            case SONIC_BOOM -> tags.add(DamageTag.SOUND);
            case FALL, FLY_INTO_WALL -> tags.add(DamageTag.FALL);
            default -> {
                // The tags say everything.
            }
        }
        encounters.listener().reduced();
        var factor = boss.factor(tags, sources(context));
        return factor == 1 ? List.of()
                : List.of(DamageModifier.of(defense, DamageOperation.MULTIPLY_TOTAL, Math.max(-1, factor - 1)).because("Defense of " + boss.definition().id()));
    }

    private static Set<String> sources(DamageContext context) {
        var sources = new HashSet<String>();
        context.path().ifPresent(path -> sources.add(path.toString()));
        context.weapon().ifPresent(weapon -> sources.add(weapon.toString()));
        context.enchantments().forEach(enchantment -> sources.add(enchantment.toString()));
        return sources;
    }
}
