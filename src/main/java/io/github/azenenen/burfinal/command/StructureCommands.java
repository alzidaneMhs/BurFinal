package io.github.azenenen.burfinal.command;

import static io.github.azenenen.burfinal.command.Arguments.group;
import static io.github.azenenen.burfinal.command.Arguments.id;
import static io.github.azenenen.burfinal.command.Arguments.literal;
import static io.github.azenenen.burfinal.command.Arguments.page;
import static io.github.azenenen.burfinal.command.Arguments.suggest;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Turn;
import io.github.azenenen.burfinal.util.Text;
import io.github.azenenen.burfinal.worldgen.WorldgenKeys;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.BlockPositionResolver;
import java.util.Collection;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

/** {@code /burfinal structure} and {@code /structure}. */
@SuppressWarnings("UnstableApiUsage")
final class StructureCommands {

    private static final int DEFAULT_RADIUS = 12_000;
    private static final Map<String, Turn> TURNS = Map.of("0", Turn.NONE, "90", Turn.RIGHT, "180", Turn.BACK, "270", Turn.LEFT);

    private final Parts parts;

    StructureCommands(Parts parts) {
        this.parts = parts;
    }

    private Collection<String> structures() {
        return parts.sites().blueprints().keySet();
    }

    LiteralArgumentBuilder<CommandSourceStack> create(String name) {
        var root = group(name, Permissions.STRUCTURE_LIST, Permissions.STRUCTURE_INFO, Permissions.STRUCTURE_LOCATE, Permissions.STRUCTURE_SPAWN, Permissions.STRUCTURE_REMOVE,
                Permissions.STRUCTURE_REPAIR, Permissions.STRUCTURE_RELOAD);
        var list = literal("list", Permissions.STRUCTURE_LIST).executes(context -> list(context, null, 1)).then(page().executes(context -> list(context, null, page(context))));
        for (var dimension : WorldgenKeys.DIMENSIONS) {
            list.then(Commands.literal(dimension).executes(context -> list(context, dimension, 1)).then(page().executes(context -> list(context, dimension, page(context)))));
        }
        list.then(Commands.argument("world", ArgumentTypes.world()).executes(context -> found(context, 1)).then(page().executes(context -> found(context, page(context)))));
        root.then(list);
        root.then(literal("info", Permissions.STRUCTURE_INFO).then(id("structure", this::structures).executes(this::info)));
        root.then(literal("locate", Permissions.STRUCTURE_LOCATE).then(id("structure", this::structures).executes(context -> locate(context, DEFAULT_RADIUS))
                .then(Commands.argument("radius", IntegerArgumentType.integer(100, 100_000)).executes(context -> locate(context, IntegerArgumentType.getInteger(context, "radius"))))));
        root.then(literal("spawn", Permissions.STRUCTURE_SPAWN).then(spawn()));
        root.then(literal("remove", Permissions.STRUCTURE_REMOVE).then(Commands.argument("instance", StringArgumentType.greedyString())
                .suggests(suggest(context -> parts.sites().known().stream().filter(Site::placed).map(Site::id).toList())).executes(this::remove)));
        root.then(literal("repair", Permissions.STRUCTURE_REPAIR).executes(this::repair));
        root.then(literal("reload", Permissions.STRUCTURE_RELOAD).executes(context -> BurFinalCommand.reload(parts, context.getSource().getSender())));
        return root;
    }

    private RequiredArgumentBuilder<CommandSourceStack, net.kyori.adventure.key.Key> spawn() {
        var rotation = Commands.argument("rotation", StringArgumentType.word()).suggests(suggest(Set.of("0", "90", "180", "270")))
                .executes(context -> spawn(context, position(context), false))
                .then(Commands.literal("preview").executes(context -> spawn(context, position(context), true)));
        var position = Commands.argument("position", ArgumentTypes.blockPosition())
                .executes(context -> spawn(context, position(context), false))
                .then(Commands.literal("preview").executes(context -> spawn(context, position(context), true)))
                .then(rotation);
        return id("structure", this::structures)
                .executes(context -> spawn(context, context.getSource().getLocation(), false))
                .then(Commands.literal("preview").executes(context -> spawn(context, context.getSource().getLocation(), true)))
                .then(Commands.argument("world", ArgumentTypes.world()).then(position));
    }

    private static Location position(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return context.getArgument("position", BlockPositionResolver.class).resolve(context.getSource()).toLocation(context.getArgument("world", World.class));
    }

    // --- Looking ---

    private int list(CommandContext<CommandSourceStack> context, String dimension, int page) {
        var definitions = parts.content().get().structures();
        var lines = parts.sites().blueprints().values().stream().filter(blueprint -> dimension == null || blueprint.dimension().equals(dimension))
                .sorted(Comparator.comparing((io.github.azenenen.burfinal.structure.Blueprint blueprint) -> WorldgenKeys.DIMENSIONS.indexOf(blueprint.dimension()))
                        .thenComparing(blueprint -> blueprint.tier()).thenComparing(blueprint -> blueprint.id()))
                .map(blueprint -> {
                    var definition = definitions.get(blueprint.id());
                    var name = definition == null ? Component.text(Text.shortId(blueprint.id()), NamedTextColor.DARK_GRAY) : definition.name();
                    return Reply.link(name, "/burfinal structure info " + Text.shortId(blueprint.id()), blueprint.id())
                            .append(Component.text(" " + blueprint.dimension() + (blueprint.boss() == null ? "" : ", boss " + Text.shortId(blueprint.boss())), NamedTextColor.GRAY));
                }).toList();
        Reply.pages(context.getSource().getSender(), "Structures" + (dimension == null ? "" : " of the " + dimension), lines, page,
                "/burfinal structure list" + (dimension == null ? "" : " " + dimension));
        return Command.SINGLE_SUCCESS;
    }

    /** The buildings that somebody has already found in a world. */
    private int found(CommandContext<CommandSourceStack> context, int page) {
        var world = context.getArgument("world", World.class);
        var lines = parts.sites().known().stream().filter(site -> site.world().equals(world.getKey())).sorted(Comparator.comparing(Site::id))
                .map(site -> at(site.id(), site.center(world)).append(Component.text(site.placed() ? " placed by a command" : "", NamedTextColor.GRAY))).toList();
        Reply.pages(context.getSource().getSender(), "Known structures in " + world.getKey(), lines, page, "/burfinal structure list " + world.getKey());
        return Command.SINGLE_SUCCESS;
    }

    private static Component at(String text, Location place) {
        return Component.text(text, NamedTextColor.WHITE).hoverEvent(HoverEvent.showText(Component.text(BossCommands.place(place) + ". Click to go there", NamedTextColor.GRAY)))
                .clickEvent(ClickEvent.suggestCommand("/execute in " + place.getWorld().getKey() + " run tp @s " + place.getBlockX() + " " + (place.getBlockY() + 1) + " " + place.getBlockZ()));
    }

    private int info(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var id = id(context, "structure");
        var blueprint = parts.sites().blueprints().get(id);
        if (blueprint == null) {
            Reply.problem(sender, "There is no structure " + id + ".");
            return 0;
        }
        var content = parts.content().get();
        var definition = content.structures().get(id);
        Reply.title(sender, definition == null ? Text.shortId(id) : definition.plainName());
        Reply.line(sender, "ID", id);
        Reply.line(sender, "Dimension", blueprint.dimension() + ", " + blueprint.place());
        Reply.line(sender, "Rarity", Component.text((definition == null ? blueprint.tier() : definition.tier()).name().toLowerCase(Locale.ROOT),
                (definition == null ? blueprint.tier() : definition.tier()).color()));
        Reply.line(sender, "Size", blueprint.wide() + " x " + blueprint.high() + " x " + blueprint.deep() + " blocks");
        Reply.line(sender, "Chests", blueprint.chests().size());
        Reply.line(sender, "Biomes", String.join(", ", content.biomes().values().stream().filter(biome -> biome.structures().contains(id)).map(biome -> biome.name()).toList()));
        var encounter = content.encounterOf(id);
        if (encounter != null) {
            Reply.line(sender, "Fight", Text.shortId(encounter.id()) + " against " + Text.shortId(encounter.boss()));
        }
        content.dungeons().values().stream().filter(dungeon -> dungeon.structure().equals(id)).findFirst().ifPresent(dungeon -> Reply.line(sender, "Dungeon", Text.shortId(dungeon.id())));
        Reply.line(sender, "Known buildings", parts.sites().known().stream().filter(site -> site.blueprint().id().equals(id)).count());
        if (definition == null) {
            Reply.problem(sender, "  Its file is missing or has a problem, so nothing happens when somebody finds it.");
        }
        return Command.SINGLE_SUCCESS;
    }

    private int locate(CommandContext<CommandSourceStack> context, int radius) {
        var sender = context.getSource().getSender();
        var id = id(context, "structure");
        var blueprint = parts.sites().blueprints().get(id);
        if (blueprint == null) {
            Reply.problem(sender, "There is no structure " + id + ".");
            return 0;
        }
        var from = context.getSource().getLocation();
        var world = parts.plugin().getServer().getWorld(WorldgenKeys.WORLDS.get(blueprint.dimension()));
        if (world == null) {
            Reply.problem(sender, "The world of this structure is not loaded. See /burfinal worldgen status.");
            return 0;
        }
        if (parts.locator().busy()) {
            Reply.problem(sender, "Others are searching already. Try again in a moment.");
            return 0;
        }
        var start = from.getWorld().equals(world) ? from : new Location(world, 0, 64, 0);
        Reply.hint(sender, "Searching within " + radius + " blocks of " + start.getBlockX() + " " + start.getBlockZ() + " in " + world.getKey() + ". This can take a while.");
        parts.locator().structure(start, blueprint, radius, found -> {
            if (found.isEmpty()) {
                Reply.problem(sender, Text.shortId(id) + " was not found within " + radius + " blocks. Try a larger radius.");
            } else {
                var place = found.get();
                sender.sendMessage(Component.text(Text.shortId(id) + " is at ", NamedTextColor.GREEN).append(at(place.getBlockX() + " " + place.getBlockZ(), place))
                        .append(Component.text(", " + Math.round(Math.hypot(place.getX() - start.getX(), place.getZ() - start.getZ())) + " blocks away.", NamedTextColor.GREEN)));
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    // --- Building ---

    /** For the building in which the player stands. */
    private int repair(CommandContext<CommandSourceStack> context) {
        var player = BurFinalCommand.player(context.getSource());
        if (player == null) {
            return 0;
        }
        var site = parts.sites().in(player.getChunk()).stream().filter(one -> one.contains(player.getLocation(), 3)).findFirst().orElse(null);
        if (site == null) {
            Reply.problem(player, "There is no building of BurFinal here. Go inside it first.");
            return 0;
        }
        parts.restorer().repair(site, player.getWorld()).whenComplete((result, failure) -> {
            if (failure != null) {
                failed(player, "structure repair", site.id(), failure);
                return;
            }
            parts.audit().record(player, "structure repair", site.id(), result.refused() == null ? result.blocks() + " blocks" : "refused: " + result.refused());
            if (result.refused() != null) {
                Reply.problem(player, site.id() + " was not changed, because " + result.refused() + ".");
            } else {
                Reply.ok(player, site.id() + (result.blocks() == 0 ? " is as it should be." : " looks as it did on the first day. " + result.blocks() + " blocks were wrong. What was in its chests is not changed."));
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private int spawn(CommandContext<CommandSourceStack> context, Location place, boolean preview) {
        var sender = context.getSource().getSender();
        var id = id(context, "structure");
        var blueprint = parts.sites().blueprints().get(id);
        if (blueprint == null) {
            Reply.problem(sender, "There is no structure " + id + ".");
            return 0;
        }
        var turn = Turn.NONE;
        if (context.getNodes().stream().anyMatch(node -> node.getNode().getName().equals("rotation"))) {
            turn = TURNS.get(StringArgumentType.getString(context, "rotation"));
            if (turn == null) {
                Reply.problem(sender, "The rotation is one of 0, 90, 180 and 270.");
                return 0;
            }
        }
        var plan = parts.placer().plan(blueprint, place, turn);
        var where = plan.x() + " " + plan.y() + " " + plan.z() + " to " + (plan.x() + plan.wide() - 1) + " " + (plan.y() + blueprint.high() - 1) + " " + (plan.z() + plan.deep() - 1)
                + " in " + plan.world().getKey();
        if (!plan.problems().isEmpty()) {
            parts.audit().record(sender, "structure spawn", id + " at " + where, "refused: " + String.join("; ", plan.problems()));
            Reply.problem(sender, Text.shortId(id) + " cannot be built from " + where + ":");
            plan.problems().forEach(problem -> Reply.hint(sender, "  - " + problem));
            return 0;
        }
        if (!plan.world().getKey().equals(WorldgenKeys.WORLDS.get(blueprint.dimension()))) {
            Reply.hint(sender, "It is made for the " + blueprint.dimension() + " of BurFinal, so it may not fit into this world.");
        }
        if (preview) {
            Reply.ok(sender, "It would be built from " + where + ". Nothing was changed.");
            return Command.SINGLE_SUCCESS;
        }
        Reply.hint(sender, "Building it. What is there now is saved first.");
        parts.placer().build(plan).whenCompleteAsync((site, failure) -> {
            if (failure != null) {
                failed(sender, "structure spawn", id + " at " + where, failure);
            } else {
                parts.audit().record(sender, "structure spawn", site.id(), "built");
                sender.sendMessage(Component.text("Built ", NamedTextColor.GREEN).append(at(site.id(), site.center(plan.world()))).append(Component.text(". ", NamedTextColor.GREEN))
                        .append(Reply.link(Component.text("[Remove it]", NamedTextColor.RED), "/burfinal structure remove " + site.id(), "Brings back what was there before")));
            }
        }, parts.mainThread());
        return Command.SINGLE_SUCCESS;
    }

    private void failed(CommandSender sender, String action, String target, Throwable failure) {
        var cause = failure.getCause() == null ? failure : failure.getCause();
        parts.audit().record(sender, action, target, "failed: " + cause.getMessage());
        Reply.problem(sender, "It did not work: " + cause.getMessage());
        if (!(cause instanceof IllegalArgumentException)) {
            parts.plugin().getComponentLogger().error("{} on {} has failed.", action, target, cause);
        }
    }

    private int remove(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var id = StringArgumentType.getString(context, "instance").strip();
        var site = parts.sites().byId(id).orElse(null);
        if (site == null) {
            Reply.problem(sender, "There is no known structure " + id + ".");
            return 0;
        }
        if (site.placed()) {
            parts.encounters().reset(site);
        }
        parts.placer().remove(site).whenCompleteAsync((problem, failure) -> {
            if (failure != null) {
                failed(sender, "structure remove", id, failure);
            } else if (problem.isPresent()) {
                parts.audit().record(sender, "structure remove", id, "refused: " + problem.get());
                Reply.problem(sender, "It cannot be removed: " + problem.get() + ".");
            } else {
                parts.audit().record(sender, "structure remove", id, "removed");
                Reply.ok(sender, "Removed. What was there before is back, except for the contents of chests.");
            }
        }, parts.mainThread());
        return Command.SINGLE_SUCCESS;
    }
}
