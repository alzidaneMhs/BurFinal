package io.github.azenenen.burfinal.config;

import io.github.azenenen.burfinal.encounter.Contributions;
import io.github.azenenen.burfinal.structure.Tier;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** config.yml, without the part that is needed before the server starts. */
public record Settings(boolean debug, ZoneId timeZone, boolean notifyLoot, boolean dropRewards, Map<String, String> commands, Limits limits,
                       Contributions.Weights contribution, int awayAfter, boolean showContribution, boolean clearVanillaProjectiles, int discoveryEvery, boolean hazards,
                       Set<String> disabledIntegrations, double mostDamage, boolean schedules, boolean roaming, boolean repair, Map<Tier, Double> books,
                       Guide guide) {

    /**
     * What helps players to find their way.
     *
     * @param invite   whether players who have never been there are told once that the worlds of BurFinal exist
     * @param signs    texts above altars, and messages about what a building wants
     * @param tracker  whether players can let themselves be led to a building
     * @param cooldown milliseconds between two searches of a player
     * @param travel   whether everybody can enter the worlds of BurFinal by command
     */
    public record Guide(boolean invite, boolean book, boolean signs, boolean tracker, long cooldown, boolean travel) {}

    /** How often a chest has a book of BurEnchant if nothing else is written, in percent. */
    private static final Map<Tier, Integer> BOOKS = Map.of(Tier.COMMON, 30, Tier.UNCOMMON, 45, Tier.RARE, 60, Tier.EPIC, 75, Tier.LEGENDARY, 90, Tier.MYTHIC, 100);

    /** What stands between a mistake in a file and a server that does not respond any more. */
    public record Limits(int bosses, int encounters, int encountersPerWorld, int projectiles, int hazards, int adds, int blocks, int modelParts, int modelsPerWorld) {}

    private static final Pattern COMMAND_NAME = Pattern.compile("[a-z0-9_-]{1,32}");

    public static Settings read(Node node) {
        node.option("language", Language.class, Language.EN);
        // Read by the bootstrap. Here it is only checked.
        var world = node.child("worldgen");
        world.flag("enabled", true);
        world.text("profile", "");
        world.reportUnknown();
        var limits = node.child("limits");
        var most = new Limits(limits.whole("bosses", 24, 1, 500), limits.whole("encounters", 16, 1, 500), limits.whole("encounters-per-world", 10, 1, 500),
                limits.whole("projectiles-per-encounter", 200, 1, 2_000), limits.whole("hazards-per-encounter", 40, 1, 500), limits.whole("adds-per-encounter", 30, 0, 300),
                limits.whole("blocks-per-encounter", 600, 0, 20_000), limits.whole("model-parts-per-boss", 64, 1, 256), limits.whole("models-per-world", 16, 0, 200));
        limits.reportUnknown();
        var contribution = node.child("contribution");
        var normal = Contributions.Weights.DEFAULT;
        var weights = new Contributions.Weights(contribution.number("damage", normal.damage(), 0, 100), contribution.number("damage-taken", normal.tanked(), 0, 100),
                contribution.number("objectives", normal.objectives(), 0, 100), contribution.number("time", normal.time(), 0, 100),
                contribution.number("damage-taken-cap-per-minute", normal.tankCap(), 0, 100_000), contribution.number("least-share", normal.leastShare(), 0, 1),
                contribution.ticks("least-time", normal.leastTime() * 20) / 20);
        if (weights.damage() + weights.tanked() + weights.objectives() + weights.time() <= 0) {
            contribution.problem("damage", "At least one kind of contribution must count");
        }
        var away = contribution.ticks("away-after", 900) / 20;
        var show = contribution.flag("show-summary", true);
        contribution.reportUnknown();
        var rewards = node.child("rewards");
        var drop = rewards.option("full-inventory", Full.class, Full.DROP) == Full.DROP;
        var commands = commands(rewards.child("commands"));
        rewards.reportUnknown();
        var loot = node.child("loot");
        var zone = loot.find("time-zone", ZoneId.systemDefault(), Settings::zone, "a time zone such as Asia/Jakarta");
        var notify = loot.flag("notify", true);
        var chances = loot.child("enchantment-books");
        var books = new EnumMap<Tier, Double>(Tier.class);
        for (var tier : Tier.values()) {
            books.put(tier, chances.number(tier.name().toLowerCase(java.util.Locale.ROOT), BOOKS.get(tier), 0, 100));
        }
        chances.reportUnknown();
        loot.reportUnknown();
        var world2 = node.child("exploration");
        var every = Math.clamp(world2.ticks("check-interval", 20), 5, 200);
        var hazards = world2.flag("biome-hazards", true);
        var roaming = world2.flag("roaming-bosses", true);
        var repair = world2.flag("repair-structures", true);
        world2.reportUnknown();
        var help = node.child("guide");
        var guide = new Guide(help.flag("invitation", true), help.flag("give-book", true), help.flag("signs", true), help.flag("tracker", true), help.millis("tracker-cooldown", 20_000),
                help.flag("travel-for-everyone", true));
        help.reportUnknown();
        var integrations = node.child("integrations");
        var disabled = new java.util.HashSet<String>();
        for (var name : integrations.keys()) {
            if (!INTEGRATIONS.contains(name)) {
                integrations.problem(name, "is not one of " + INTEGRATIONS);
            } else if (!integrations.flag(name, true)) {
                disabled.add(name);
            }
        }
        var fights = node.child("encounters");
        var settings = new Settings(node.flag("debug", false), zone, notify, drop, commands, most, weights, away, show, fights.flag("clear-projectiles", true), every, hazards,
                Set.copyOf(disabled), fights.number("most-damage-per-hit", 60, 1, 1_000_000), fights.flag("schedules", true), roaming, repair, java.util.Collections.unmodifiableMap(books), guide);
        fights.reportUnknown();
        node.reportUnknown();
        return settings;
    }

    private enum Language { EN }

    private enum Full { DROP, KEEP }

    public static final Set<String> INTEGRATIONS = Set.of("burcore", "burpath", "burenchant", "akashic", "worldguard", "placeholderapi");

    private static ZoneId zone(String name) {
        try {
            return name.equalsIgnoreCase("server") ? ZoneId.systemDefault() : ZoneId.of(name);
        } catch (DateTimeException exception) {
            return null;
        }
    }

    /** Only these commands can ever be run as a reward. Tables refer to them by their name. */
    private static Map<String, String> commands(Node node) {
        var commands = new HashMap<String, String>();
        for (var name : node.keys()) {
            var template = node.text(name, "").strip();
            if (!COMMAND_NAME.matcher(name).matches()) {
                node.problem(name, "can only have the characters a-z, 0-9, _ and -");
            } else if (template.isEmpty() || template.startsWith("/") || template.contains("\n")) {
                node.problem(name, "must be one command without a slash");
            } else {
                commands.put(name, template);
            }
        }
        return Map.copyOf(commands);
    }
}
