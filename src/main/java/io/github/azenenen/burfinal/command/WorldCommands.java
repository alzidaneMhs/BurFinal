package io.github.azenenen.burfinal.command;

import static io.github.azenenen.burfinal.command.Arguments.group;
import static io.github.azenenen.burfinal.command.Arguments.id;
import static io.github.azenenen.burfinal.command.Arguments.literal;
import static io.github.azenenen.burfinal.command.Arguments.page;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.util.Text;
import io.github.azenenen.burfinal.worldgen.WorldgenKeys;
import io.github.azenenen.burfinal.worldgen.WorldgenReport;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Locale;
import java.util.TreeSet;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Biome;

/** {@code world}, {@code biome} and {@code worldgen}. */
@SuppressWarnings("UnstableApiUsage")
final class WorldCommands {

    private static final int BIOME_RADIUS = 6_400;

    private final Parts parts;

    WorldCommands(Parts parts) {
        this.parts = parts;
    }

    private Collection<String> biomes() {
        return parts.content().get().biomes().keySet();
    }

    void add(LiteralArgumentBuilder<CommandSourceStack> root) {
        var enter = Commands.literal("enter").requires(source -> source.getSender().hasPermission(Permissions.WORLD_ENTER) || parts.content().get().settings().guide().travel());
        for (var dimension : WorldgenKeys.DIMENSIONS) {
            enter.then(Commands.literal(dimension).executes(context -> enter(context, dimension)));
        }
        root.then(group("world", Permissions.WORLD_ENTER, Permissions.WORLD_LEAVE, Permissions.WORLD_CREATE)
                .then(enter)
                .then(literal("leave", Permissions.WORLD_LEAVE).executes(this::leave))
                .then(literal("create", Permissions.WORLD_CREATE).executes(this::create)));
        root.then(group("biome", Permissions.BIOME_LIST, Permissions.BIOME_INFO, Permissions.BIOME_LOCATE, Permissions.BIOME_RELOAD)
                .then(literal("list", Permissions.BIOME_LIST).executes(context -> list(context, 1)).then(page().executes(context -> list(context, page(context)))))
                .then(literal("info", Permissions.BIOME_INFO).then(id("biome", this::biomes).executes(this::info)))
                .then(literal("locate", Permissions.BIOME_LOCATE).then(id("biome", this::biomes).executes(context -> locate(context, null))
                        .then(Commands.argument("world", ArgumentTypes.world()).executes(context -> locate(context, context.getArgument("world", World.class))))))
                .then(literal("reload", Permissions.BIOME_RELOAD).executes(context -> BurFinalCommand.reload(parts, context.getSource().getSender()))));
        root.then(group("worldgen", Permissions.WORLDGEN_STATUS, Permissions.WORLDGEN_VALIDATE)
                .then(literal("status", Permissions.WORLDGEN_STATUS).executes(this::status)
                        .then(Commands.argument("world", ArgumentTypes.world()).executes(this::world)))
                .then(literal("validate", Permissions.WORLDGEN_VALIDATE).executes(this::validate)));
    }

    // --- Worlds ---

    private int enter(CommandContext<CommandSourceStack> context, String dimension) {
        var sender = context.getSource().getSender();
        var player = BurFinalCommand.player(context.getSource());
        if (player == null) {
            return 0;
        }
        var world = parts.plugin().getServer().getWorld(WorldgenKeys.WORLDS.get(dimension));
        if (world == null) {
            Reply.problem(sender, "This world is not loaded. An administrator can see why with /burfinal worldgen status.");
            return 0;
        }
        if (!player.hasPermission(Permissions.WORLD_ENTER) && parts.encounters().running().stream().anyMatch(encounter -> encounter.fighters().contains(player))) {
            parts.content().get().messages().send(player, "world.in-fight");
            return 0;
        }
        parts.content().get().messages().send(player, "world.searching");
        parts.worlds().enter(player, world).whenCompleteAsync((there, failure) -> {
            if (failure != null) {
                parts.plugin().getComponentLogger().error("{} could not be brought into {}.", player.getName(), world.getKey(), failure);
            }
            if (failure != null || !there) {
                parts.content().get().messages().send(player, "world.no-place");
            } else {
                parts.content().get().messages().send(player, "world.entered");
            }
        }, parts.mainThread());
        return Command.SINGLE_SUCCESS;
    }

    private int leave(CommandContext<CommandSourceStack> context) {
        var player = BurFinalCommand.player(context.getSource());
        if (player == null) {
            return 0;
        }
        if (!WorldgenKeys.ours(player.getWorld().getKey())) {
            parts.content().get().messages().send(player, "world.not-inside");
            return 0;
        }
        parts.worlds().leave(player).exceptionally(failure -> {
            parts.plugin().getComponentLogger().error("{} could not be brought back.", player.getName(), failure);
            return false;
        });
        return Command.SINGLE_SUCCESS;
    }

    /** There is no safe way to add such a world while the server runs, so this only explains what to do. */
    private int create(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        Reply.title(sender, "The worlds of BurFinal");
        for (var dimension : WorldgenKeys.DIMENSIONS) {
            var key = WorldgenKeys.WORLDS.get(dimension);
            var world = parts.plugin().getServer().getWorld(key);
            Reply.line(sender, key.asString(), world == null ? Component.text("not loaded", NamedTextColor.RED) : Component.text("loaded, seed " + world.getSeed(), NamedTextColor.GREEN));
        }
        Reply.hint(sender, "The server creates them by itself when it starts with BurFinal. This command changes nothing, because Minecraft cannot add such worlds while it runs.");
        Reply.hint(sender, "Before the first start: choose the seed with level-seed in server.properties, and the profile (DEFAULT, DRAMATIC or EXTREME) with worldgen.profile in "
                + "plugins/BurFinal/config.yml.");
        Reply.hint(sender, "To create a world again with other settings: stop the server, make a backup, and delete only the folder of that world. /burfinal worldgen status shows it.");
        return Command.SINGLE_SUCCESS;
    }

    // --- Biomes ---

    private int list(CommandContext<CommandSourceStack> context, int page) {
        var lines = parts.content().get().biomes().values().stream()
                .sorted(Comparator.comparing((io.github.azenenen.burfinal.biome.BiomeDefinition biome) -> !biome.signature())
                        .thenComparing(biome -> WorldgenKeys.DIMENSIONS.indexOf(biome.dimension().toLowerCase(Locale.ROOT))).thenComparing(biome -> biome.name()))
                .map(biome -> Reply.link(Component.text(biome.name(), biome.signature() ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.WHITE),
                        "/burfinal biome info " + Text.shortId(biome.id()), biome.id()).append(Component.text(" " + biome.dimension().toLowerCase(Locale.ROOT), NamedTextColor.GRAY))).toList();
        Reply.pages(context.getSource().getSender(), "Biomes", lines, page, "/burfinal biome list");
        return Command.SINGLE_SUCCESS;
    }

    private int info(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var id = id(context, "biome");
        var biome = parts.content().get().biomes().get(id);
        if (biome == null) {
            Reply.problem(sender, "There is no biome " + id + ".");
            return 0;
        }
        Reply.title(sender, biome.name());
        Reply.line(sender, "ID", id);
        Reply.line(sender, "Dimension", biome.dimension().toLowerCase(Locale.ROOT));
        Reply.line(sender, "Registered", registered(id) == null ? Component.text("no, see /burfinal worldgen status", NamedTextColor.RED) : Component.text("yes", NamedTextColor.GREEN));
        Reply.line(sender, "Hazards", biome.hazards().isEmpty() ? "none" : String.join(", ", biome.hazards().stream().map(hazard -> hazard.id()).toList()));
        Reply.line(sender, "Roaming bosses", biome.roaming().isEmpty() ? "none" : String.join(", ", biome.roaming().stream().map(rule -> Text.shortId(rule.boss())).toList()));
        Reply.line(sender, "Structures", biome.structures().isEmpty() ? "none" : String.join(", ", biome.structures().stream().map(Text::shortId).toList()));
        if (biome.warden() != null) {
            Reply.line(sender, "Wardens", "at most " + biome.warden().limit() + " in the world, one every " + Text.duration(biome.warden().cooldown()));
        }
        return Command.SINGLE_SUCCESS;
    }

    private static Biome registered(String id) {
        return RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(NamespacedKey.fromString(id));
    }

    private int locate(CommandContext<CommandSourceStack> context, World wanted) {
        var sender = context.getSource().getSender();
        var id = id(context, "biome");
        var definition = parts.content().get().biomes().get(id);
        var biome = definition == null ? null : registered(id);
        if (biome == null) {
            Reply.problem(sender, definition == null ? "There is no biome " + id + "." : "This biome is not registered. See /burfinal worldgen status.");
            return 0;
        }
        var world = wanted != null ? wanted : parts.plugin().getServer().getWorld(WorldgenKeys.WORLDS.get(definition.dimension().toLowerCase(Locale.ROOT)));
        if (world == null) {
            Reply.problem(sender, "The world of this biome is not loaded. See /burfinal worldgen status.");
            return 0;
        }
        if (parts.locator().busy()) {
            Reply.problem(sender, "Others are searching already. Try again in a moment.");
            return 0;
        }
        var from = context.getSource().getLocation();
        var start = from.getWorld().equals(world) ? from : new Location(world, 0, 64, 0);
        Reply.hint(sender, "Searching within " + BIOME_RADIUS + " blocks of " + start.getBlockX() + " " + start.getBlockZ() + " in " + world.getKey() + ".");
        parts.locator().biome(start, biome, BIOME_RADIUS, found -> {
            if (found.isEmpty()) {
                Reply.problem(sender, definition.name() + " was not found within " + BIOME_RADIUS + " blocks.");
                return;
            }
            var place = found.get();
            var command = "/execute in " + world.getKey() + " run tp @s " + place.getBlockX() + " " + (definition.dimension().equals("OVERWORLD") && place.getBlockY() < 40 ? place.getBlockY() : 200)
                    + " " + place.getBlockZ();
            sender.sendMessage(Component.text(definition.name() + " is at ", NamedTextColor.GREEN).append(Reply.link(Component.text(place.getBlockX() + " " + place.getBlockY() + " "
                    + place.getBlockZ(), NamedTextColor.WHITE), command, "Click to go there. Better do it in creative or spectator mode"))
                    .append(Component.text(", " + Math.round(Math.hypot(place.getX() - start.getX(), place.getZ() - start.getZ())) + " blocks away.", NamedTextColor.GREEN)));
        });
        return Command.SINGLE_SUCCESS;
    }

    // --- World generation ---

    static Component describe(WorldgenReport.Line line) {
        var mark = switch (line.result()) {
            case OK -> Component.text("[OK] ", NamedTextColor.GREEN);
            case WARNING -> Component.text("[WARNING] ", NamedTextColor.YELLOW);
            case PROBLEM -> Component.text("[PROBLEM] ", NamedTextColor.RED);
        };
        return mark.append(Component.text(line.text(), NamedTextColor.GRAY));
    }

    private int status(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        Reply.title(sender, "BurFinal world generation");
        parts.worldgen().inspect().lines().forEach(line -> sender.sendMessage(describe(line)));
        return Command.SINGLE_SUCCESS;
    }

    private int world(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var world = context.getArgument("world", World.class);
        Reply.title(sender, world.getKey().asString());
        Reply.line(sender, "Belongs to BurFinal", WorldgenKeys.WORLDS.containsValue(world.getKey()) ? "yes" : "no, its generation is not changed");
        Reply.line(sender, "Seed", world.getSeed());
        Reply.line(sender, "Height", world.getMinHeight() + " to " + (world.getMaxHeight() - 1));
        Reply.line(sender, "Loaded chunks", world.getChunkCount());
        Reply.line(sender, "Known structures", parts.sites().known().stream().filter(site -> site.world().equals(world.getKey())).count());
        Reply.line(sender, "Active fights", parts.encounters().running().stream().filter(encounter -> encounter.arena().world().equals(world)).count());
        return Command.SINGLE_SUCCESS;
    }

    private int validate(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var content = parts.content().get();
        var problems = new ArrayList<String>();
        parts.worldgen().inspect().lines().stream().filter(line -> line.result() == WorldgenReport.Result.PROBLEM).forEach(line -> problems.add(line.text()));
        var blueprints = parts.sites().blueprints();
        blueprints.keySet().stream().filter(id -> !content.structures().containsKey(id)).forEach(id -> problems.add("The file of the structure " + id + " is missing or was not used"));
        content.structures().keySet().stream().filter(id -> !blueprints.containsKey(id)).forEach(id -> problems.add("The structure " + id + " has a file, but no blocks"));
        var profiles = new TreeSet<String>();
        blueprints.values().forEach(blueprint -> blueprint.chests().forEach(chest -> profiles.add(chest.profile())));
        profiles.stream().filter(id -> !content.lootProfiles().containsKey(id)).forEach(id -> problems.add("The loot profile " + id + " is missing"));
        for (var profile : profiles) {
            var table = new NamespacedKey(Node.NAMESPACE, "managed/" + Text.shortId(profile));
            if (!parts.worldgen().hasLootTable(table)) {
                problems.add("Minecraft does not know the loot table " + table);
            }
        }
        for (var blueprint : blueprints.values()) {
            if (blueprint.boss() != null && content.encounterOf(blueprint.id()) == null) {
                problems.add("The structure " + blueprint.id() + " has a boss, but no encounter");
            }
        }
        for (var biome : content.biomes().values()) {
            biome.structures().stream().filter(id -> !blueprints.containsKey(id)).forEach(id -> problems.add("The biome " + biome.id() + " names the structure " + id + ", which does not exist"));
        }
        Reply.title(sender, "Checked " + content.biomes().size() + " biomes, " + blueprints.size() + " structures and " + profiles.size() + " loot profiles");
        if (problems.isEmpty()) {
            Reply.ok(sender, "Everything is there. Whether it looks right can only be seen in the game.");
            return Command.SINGLE_SUCCESS;
        }
        problems.stream().limit(15).forEach(problem -> Reply.problem(sender, "  " + problem));
        if (problems.size() > 15) {
            Reply.hint(sender, "  ... and " + (problems.size() - 15) + " more, see the console");
            problems.forEach(problem -> parts.plugin().getComponentLogger().warn(problem));
        }
        return 0;
    }
}
