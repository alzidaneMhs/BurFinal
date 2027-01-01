package io.github.azenenen.burfinal.command;

import static io.github.azenenen.burfinal.command.Arguments.group;
import static io.github.azenenen.burfinal.command.Arguments.id;
import static io.github.azenenen.burfinal.command.Arguments.literal;
import static io.github.azenenen.burfinal.command.Arguments.suggest;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.dungeon.DungeonDefinition;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.util.Text;
import io.github.azenenen.burfinal.worldgen.WorldgenKeys;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;

/** {@code dungeon}, {@code loot}, {@code rewards}, {@code journal} and {@code discover}. */
@SuppressWarnings("UnstableApiUsage")
final class DungeonCommands {

    private static final int RADIUS = 12_000;

    private final Parts parts;

    DungeonCommands(Parts parts) {
        this.parts = parts;
    }

    private Collection<String> dungeons() {
        return parts.content().get().dungeons().keySet();
    }

    private Collection<String> known() {
        return parts.sites().known().stream().map(Site::id).toList();
    }

    void add(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(group("dungeon", Permissions.DUNGEON_LIST, Permissions.DUNGEON_ENTER, Permissions.DUNGEON_RESET)
                .then(literal("list", Permissions.DUNGEON_LIST).executes(this::list))
                .then(literal("enter", Permissions.DUNGEON_ENTER).then(id("dungeon", this::dungeons)
                        .executes(context -> {
                            var player = BurFinalCommand.player(context.getSource());
                            return player == null ? 0 : enter(context, List.of(player));
                        })
                        .then(Commands.literal("party").executes(context -> {
                            var player = BurFinalCommand.player(context.getSource());
                            return player == null ? 0 : enter(context, party(player));
                        }))
                        .then(Commands.argument("players", ArgumentTypes.players()).executes(context -> enter(context,
                                context.getArgument("players", PlayerSelectorArgumentResolver.class).resolve(context.getSource()))))))
                .then(literal("reset", Permissions.DUNGEON_RESET).then(Commands.argument("target", StringArgumentType.greedyString()).suggests(suggest(context -> {
                    var names = new ArrayList<>(dungeons());
                    parts.sites().known().stream().filter(site -> parts.dungeons().of(site).isPresent()).map(Site::id).forEach(names::add);
                    return names;
                })).executes(this::reset))));
        root.then(group("loot", Permissions.LOOT_STATUS, Permissions.LOOT_RESET)
                .then(literal("status", Permissions.LOOT_STATUS).executes(context -> lootStatus(context, null))
                        .then(Commands.argument("instance", StringArgumentType.greedyString()).suggests(suggest(context -> known()))
                                .executes(context -> lootStatus(context, StringArgumentType.getString(context, "instance").strip()))))
                .then(literal("reset", Permissions.LOOT_RESET).then(Commands.argument("target", StringArgumentType.greedyString()).suggests(suggest(context -> {
                    var names = new ArrayList<>(parts.content().get().lootProfiles().keySet());
                    names.addAll(known());
                    return names;
                })).executes(this::lootReset))));
        root.then(literal("rewards", Permissions.REWARDS).executes(context -> {
            var player = BurFinalCommand.player(context.getSource());
            if (player == null) {
                return 0;
            }
            parts.rewards().claim(player, false);
            return Command.SINGLE_SUCCESS;
        }));
        root.then(literal("journal", Permissions.JOURNAL).executes(this::journal));
        root.then(literal("discover", Permissions.DISCOVER).then(Commands.argument("player", ArgumentTypes.player())
                .then(id("structure", () -> parts.content().get().structures().keySet()).executes(this::discover))));
    }

    // --- Dungeons ---

    private int list(CommandContext<CommandSourceStack> context) {
        var lines = parts.content().get().dungeons().values().stream().map(dungeon -> Reply.link(Component.text(dungeon.plainName(), NamedTextColor.WHITE),
                "/burfinal dungeon enter " + Text.shortId(dungeon.id()), dungeon.id()).append(Component.text(" in " + Text.shortId(dungeon.structure()), NamedTextColor.GRAY))).toList();
        Reply.pages(context.getSource().getSender(), "Dungeons", lines, 1, "/burfinal dungeon list");
        return Command.SINGLE_SUCCESS;
    }

    /** Everybody in the same scoreboard team who is on the server. */
    private static List<Player> party(Player player) {
        var team = player.getScoreboard().getEntityTeam(player);
        if (team == null) {
            return List.of(player);
        }
        var others = new ArrayList<Player>();
        others.add(player);
        team.getEntries().stream().map(name -> player.getServer().getPlayerExact(name)).filter(Objects::nonNull).filter(other -> !other.equals(player)).forEach(others::add);
        return others;
    }

    private int enter(CommandContext<CommandSourceStack> context, List<Player> players) {
        var sender = context.getSource().getSender();
        var id = id(context, "dungeon");
        var dungeon = parts.content().get().dungeons().get(id);
        if (dungeon == null) {
            Reply.problem(sender, "There is no dungeon " + id + ".");
            return 0;
        }
        var blueprint = parts.sites().blueprints().get(dungeon.structure());
        var world = parts.plugin().getServer().getWorld(WorldgenKeys.WORLDS.get(blueprint.dimension()));
        if (world == null) {
            Reply.problem(sender, "The world of this dungeon is not loaded. See /burfinal worldgen status.");
            return 0;
        }
        var from = context.getSource().getLocation();
        var start = from.getWorld().equals(world) ? from : new Location(world, 0, 64, 0);
        var known = parts.dungeons().nearest(dungeon, start);
        if (known.isPresent()) {
            bring(sender, dungeon, world, known.get().center(world), players);
            return Command.SINGLE_SUCCESS;
        }
        if (parts.locator().busy()) {
            Reply.problem(sender, "Others are searching already. Try again in a moment.");
            return 0;
        }
        Reply.hint(sender, "Nobody has found this dungeon yet. Searching for one, which can take a while.");
        parts.locator().structure(start, blueprint, RADIUS, found -> {
            if (found.isEmpty()) {
                Reply.problem(sender, "There is none within " + RADIUS + " blocks.");
            } else {
                bring(sender, dungeon, world, found.get(), players);
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private void bring(CommandSender sender, DungeonDefinition dungeon, World world, Location near, List<Player> players) {
        around(world, near).thenApplyAsync(ready -> {
            var site = parts.sites().in(world.getChunkAt(near.getBlockX() >> 4, near.getBlockZ() >> 4)).stream().filter(one -> one.blueprint().id().equals(dungeon.structure())).findFirst();
            var entrance = site.flatMap(one -> parts.dungeons().entrance(dungeon, one, world));
            if (entrance.isEmpty()) {
                Reply.problem(sender, "There is no safe place at the entrance near " + BossCommands.place(near) + ".");
                return 0;
            }
            parts.dungeons().again(players, site.get());
            for (var player : players) {
                parts.worlds().remember(player);
                player.teleportAsync(entrance.get(), PlayerTeleportEvent.TeleportCause.COMMAND);
            }
            parts.audit().record(sender, "dungeon enter", site.get().id(), players.size() + " players");
            Reply.ok(sender, "Brought " + (players.size() == 1 ? players.getFirst().getName() : players.size() + " players") + " to " + dungeon.plainName() + ".");
            return players.size();
        }, parts.mainThread()).exceptionally(failure -> {
            parts.plugin().getComponentLogger().error("Nobody could be brought into {}.", dungeon.id(), failure);
            Reply.problem(sender, "It did not work, see the console.");
            return 0;
        });
    }

    /** Loads everything in which a building can be. */
    private static CompletableFuture<Void> around(World world, Location place) {
        var chunks = new ArrayList<CompletableFuture<?>>();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                chunks.add(world.getChunkAtAsync((place.getBlockX() >> 4) + x, (place.getBlockZ() >> 4) + z));
            }
        }
        return CompletableFuture.allOf(chunks.toArray(CompletableFuture[]::new));
    }

    private int reset(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var target = StringArgumentType.getString(context, "target").strip();
        var site = parts.sites().byId(target);
        List<Site> sites;
        if (site.isPresent()) {
            sites = List.of(site.get());
        } else {
            var dungeon = parts.content().get().dungeons().get(target.contains(":") ? target : Node.NAMESPACE + ":" + target);
            if (dungeon == null) {
                Reply.problem(sender, "There is no dungeon and no known structure " + target + ".");
                return 0;
            }
            sites = parts.sites().known().stream().filter(one -> one.blueprint().id().equals(dungeon.structure())).toList();
            parts.dungeons().forget(dungeon.id());
        }
        for (var one : sites) {
            parts.encounters().reset(one);
            parts.loot().reset(one.id());
        }
        parts.audit().record(sender, "dungeon reset", target, sites.size() + " buildings");
        Reply.ok(sender, "Reset " + sites.size() + (sites.size() == 1 ? " building" : " buildings") + ": its fight, its progress and its chests. Chests of players are never touched.");
        return Command.SINGLE_SUCCESS;
    }

    // --- Loot ---

    private int lootStatus(CommandContext<CommandSourceStack> context, String instance) {
        var sender = context.getSource().getSender();
        Optional<Site> site;
        if (instance != null) {
            site = parts.sites().byId(instance);
        } else {
            var here = context.getSource().getLocation();
            site = parts.sites().in(here.getChunk()).stream().filter(one -> one.contains(here, 3)).findFirst();
        }
        if (site.isEmpty()) {
            Reply.problem(sender, instance == null ? "You are not in a structure of BurFinal. Go into one, or name an instance." : "There is no known structure " + instance + ".");
            return 0;
        }
        parts.loot().status(site.get()).whenCompleteAsync((all, failure) -> {
            if (failure != null) {
                parts.plugin().getComponentLogger().error("The state of the chests could not be read.", failure);
                Reply.problem(sender, "It could not be read, see the console.");
                return;
            }
            Reply.title(sender, "Chests of " + site.get().id());
            for (var status : all) {
                Reply.line(sender, Text.shortId(status.profile()), status.mode().toLowerCase(java.util.Locale.ROOT).replace('_', ' ') + ", " + status.containers() + " filled"
                        + (status.since() == 0 ? ", never opened" : status.next() == 0 ? "" : ", again in " + Text.duration(status.next() - System.currentTimeMillis())));
            }
            if (all.isEmpty()) {
                Reply.hint(sender, "  It has no chests.");
            }
        }, parts.mainThread());
        return Command.SINGLE_SUCCESS;
    }

    private int lootReset(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var written = StringArgumentType.getString(context, "target").strip();
        var profile = written.contains(":") ? written : Node.NAMESPACE + ":" + written;
        var target = parts.sites().byId(written).isPresent() ? written : profile;
        if (parts.sites().byId(target).isEmpty() && !parts.content().get().lootProfiles().containsKey(target)) {
            Reply.problem(sender, "There is no known structure and no loot profile " + written + ".");
            return 0;
        }
        parts.loot().reset(target).whenCompleteAsync((count, failure) -> {
            if (failure != null) {
                parts.plugin().getComponentLogger().error("The chests of {} could not be reset.", target, failure);
                Reply.problem(sender, "It did not work, see the console.");
            } else {
                parts.audit().record(sender, "loot reset", target, count + " chests");
                Reply.ok(sender, "Done. " + count + " chests are filled again when somebody opens them.");
            }
        }, parts.mainThread());
        return Command.SINGLE_SUCCESS;
    }

    // --- Discoveries ---

    private int journal(CommandContext<CommandSourceStack> context) {
        var player = BurFinalCommand.player(context.getSource());
        if (player == null) {
            return 0;
        }
        var content = parts.content().get();
        var biomes = parts.discoveries().names(player.getUniqueId(), io.github.azenenen.burfinal.discovery.Discoveries.Kind.BIOME).stream().map(id -> content.biomes().get(id))
                .filter(Objects::nonNull).map(biome -> Component.text(biome.name(), NamedTextColor.WHITE)).toList();
        var structures = parts.discoveries().names(player.getUniqueId(), io.github.azenenen.burfinal.discovery.Discoveries.Kind.STRUCTURE).stream()
                .map(id -> content.structures().get(id)).filter(Objects::nonNull).map(structure -> structure.name()).toList();
        content.messages().send(player, "journal.title", "structures", structures.size(), "all-structures", content.structures().size(), "biomes", biomes.size(), "all-biomes",
                content.biomes().size());
        var separator = net.kyori.adventure.text.JoinConfiguration.commas(true);
        content.messages().send(player, "journal.structures", "list", Component.join(separator, structures));
        content.messages().send(player, "journal.biomes", "list", Component.join(separator, biomes));
        return Command.SINGLE_SUCCESS;
    }

    private int discover(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var sender = context.getSource().getSender();
        var player = context.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(context.getSource()).getFirst();
        var id = id(context, "structure");
        var definition = parts.content().get().structures().get(id);
        if (definition == null) {
            Reply.problem(sender, "There is no structure " + id + ".");
            return 0;
        }
        var fresh = parts.explorer().reveal(player, definition);
        parts.audit().record(sender, "discover", player.getName() + " " + id, fresh ? "new" : "already known");
        if (fresh) {
            Reply.ok(sender, player.getName() + " has now found " + definition.plainName() + ".");
        } else {
            Reply.hint(sender, player.getName() + " has already found " + definition.plainName() + ".");
        }
        return Command.SINGLE_SUCCESS;
    }
}
