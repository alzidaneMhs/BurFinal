package io.github.azenenen.burfinal.command;

import static io.github.azenenen.burfinal.command.Arguments.id;
import static io.github.azenenen.burfinal.command.Arguments.literal;
import static io.github.azenenen.burfinal.command.Arguments.page;
import static io.github.azenenen.burfinal.command.Arguments.suggest;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.azenenen.burfinal.boss.BossDefinition;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.encounter.Encounter;
import io.github.azenenen.burfinal.encounter.EncounterDefinition;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.util.Text;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.FinePositionResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code spawn}, {@code despawn}, {@code list}, {@code info}, {@code encounter} and {@code give}. */
@SuppressWarnings("UnstableApiUsage")
final class BossCommands {

    private final Parts parts;

    BossCommands(Parts parts) {
        this.parts = parts;
    }

    private Collection<String> bosses() {
        return parts.content().get().bosses().keySet();
    }

    private Collection<String> encounters() {
        return parts.content().get().encounters().keySet();
    }

    private Collection<String> active() {
        var names = new ArrayList<String>();
        for (var encounter : parts.encounters().running()) {
            names.add(encounter.id().toString());
            names.add(encounter.definition().boss());
        }
        return names.stream().distinct().toList();
    }

    void add(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(literal("spawn", Permissions.SPAWN).then(id("boss", this::bosses)
                .executes(context -> spawn(context, context.getSource().getLocation()))
                .then(Commands.argument("position", ArgumentTypes.finePosition(true))
                        .executes(context -> spawn(context, position(context, context.getSource().getLocation().getWorld())))
                        .then(Commands.argument("world", ArgumentTypes.world()).executes(context -> spawn(context, position(context, context.getArgument("world", World.class))))))));
        root.then(literal("despawn", Permissions.DESPAWN).then(Commands.argument("target", StringArgumentType.greedyString()).suggests(suggest(context -> {
            var names = new ArrayList<>(active());
            names.add("all");
            return names;
        })).executes(this::despawn)));
        root.then(literal("list", Permissions.LIST).executes(context -> bosses(context, 1))
                .then(Commands.literal("bosses").executes(context -> bosses(context, 1)).then(page().executes(context -> bosses(context, page(context)))))
                .then(Commands.literal("active").executes(this::active))
                .then(Commands.literal("encounters").executes(context -> fights(context, 1)).then(page().executes(context -> fights(context, page(context)))))
                .then(Commands.literal("schedules").executes(this::schedules)));
        root.then(literal("info", Permissions.INFO).then(Commands.argument("target", StringArgumentType.greedyString()).suggests(suggest(context -> {
            var names = new ArrayList<>(bosses());
            names.addAll(active());
            return names.stream().distinct().toList();
        })).executes(this::info)));
        root.then(literal("encounter", Permissions.ENCOUNTER)
                .then(Commands.literal("start").then(id("encounter", this::encounters).executes(this::start)))
                .then(Commands.literal("stop").then(Commands.argument("target", StringArgumentType.greedyString()).suggests(suggest(context -> active())).executes(this::despawn))));
        root.then(literal("give", Permissions.GIVE).then(id("item", () -> parts.content().get().items().custom().keySet())
                .executes(context -> give(context, 1, BurFinalCommand.player(context.getSource())))
                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                        .executes(context -> give(context, IntegerArgumentType.getInteger(context, "amount"), BurFinalCommand.player(context.getSource())))
                        .then(Commands.argument("player", ArgumentTypes.player()).executes(context -> give(context, IntegerArgumentType.getInteger(context, "amount"),
                                context.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(context.getSource()).getFirst()))))));
    }

    static Location position(CommandContext<CommandSourceStack> context, World world) throws CommandSyntaxException {
        return context.getArgument("position", FinePositionResolver.class).resolve(context.getSource()).toLocation(world);
    }

    private int spawn(CommandContext<CommandSourceStack> context, Location place) {
        var sender = context.getSource().getSender();
        var boss = id(context, "boss");
        if (!bosses().contains(boss)) {
            Reply.problem(sender, "There is no boss " + boss + ".");
            return 0;
        }
        return started(sender, "spawn", boss, parts.encounters().start(EncounterDefinition.simple(boss, EncounterDefinition.Trigger.SCRIPTED, null), place, null));
    }

    private int started(CommandSender sender, String action, String target, Encounters.Start start) {
        if (!start.started()) {
            parts.audit().record(sender, action, target, "refused: " + Text.plain(start.problem()));
            sender.sendMessage(start.problem());
            return 0;
        }
        var id = start.encounter().id().toString();
        parts.audit().record(sender, action, target, "started " + id);
        sender.sendMessage(Component.text("Started ", NamedTextColor.GREEN).append(Component.text(Text.shortId(target), NamedTextColor.WHITE)).append(Component.text(". "))
                .append(Reply.link(Component.text("[Stop it]", NamedTextColor.RED), "/burfinal encounter stop " + id, id)));
        return Command.SINGLE_SUCCESS;
    }

    private int start(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var id = id(context, "encounter");
        var definition = parts.content().get().encounters().get(id);
        if (definition == null) {
            Reply.problem(sender, "There is no encounter " + id + ".");
            return 0;
        }
        var place = context.getSource().getLocation();
        if (definition.structure() == null) {
            return started(sender, "encounter start", id, parts.encounters().start(definition, place, sender instanceof Player player ? player : null));
        }
        var site = site(definition.structure(), place);
        if (site == null) {
            Reply.problem(sender, "This encounter belongs to the structure " + Text.shortId(definition.structure()) + ". Go there first, or use /burfinal spawn "
                    + Text.shortId(definition.boss()) + " for the boss alone.");
            return 0;
        }
        return started(sender, "encounter start", id + " at " + site.id(), parts.encounters().start(definition, site, sender instanceof Player player ? player : null));
    }

    /** The building of a kind in which somebody is. */
    private Site site(String structure, Location place) {
        return !place.isChunkLoaded() ? null : parts.sites().in(place.getChunk()).stream().filter(site -> site.blueprint().id().equals(structure) && site.contains(place, 8))
                .findFirst().orElse(null);
    }

    /** The fights that are meant: one ID, all with the same boss or file, or all. */
    private List<Encounter> meant(String target) {
        var complete = target.contains(":") ? target : Node.NAMESPACE + ":" + target;
        return parts.encounters().running().stream().filter(encounter -> target.equals("all") || encounter.id().toString().equals(target) || encounter.definition().id().equals(complete)
                || encounter.bosses().stream().anyMatch(boss -> boss.id().toString().equals(target) || boss.definition().id().equals(complete))).toList();
    }

    private int despawn(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var target = StringArgumentType.getString(context, "target").strip();
        var stopped = 0;
        for (var encounter : meant(target)) {
            stopped += parts.encounters().stop(encounter.id(), "stopped by " + sender.getName()) ? 1 : 0;
        }
        parts.audit().record(sender, "encounter stop", target, stopped + " stopped");
        if (stopped == 0) {
            Reply.problem(sender, "No fight or boss of this name is active.");
            return 0;
        }
        Reply.ok(sender, stopped == 1 ? "Stopped one fight. Nobody gets a reward for it." : "Stopped " + stopped + " fights. Nobody gets a reward for them.");
        return stopped;
    }

    // --- Looking ---

    private static Component entry(String id, Component name, String detail, String command) {
        return Reply.link(name.colorIfAbsent(NamedTextColor.WHITE), command, id).append(Component.text(" " + detail, NamedTextColor.GRAY));
    }

    private int bosses(CommandContext<CommandSourceStack> context, int page) {
        var lines = parts.content().get().bosses().values().stream().sorted(java.util.Comparator.comparing(BossDefinition::category).thenComparing(BossDefinition::id))
                .map(boss -> entry(boss.id(), boss.name(), boss.category().name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ') + ", " + Text.number(boss.health()) + " health",
                        "/burfinal info " + Text.shortId(boss.id()))).toList();
        Reply.pages(context.getSource().getSender(), "Bosses", lines, page, "/burfinal list bosses");
        return Command.SINGLE_SUCCESS;
    }

    private int fights(CommandContext<CommandSourceStack> context, int page) {
        var lines = parts.content().get().encounters().values().stream()
                .map(encounter -> entry(encounter.id(), Component.text(Text.shortId(encounter.id())), "boss " + Text.shortId(encounter.boss()) + ", "
                        + encounter.trigger().name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '), "/burfinal encounter start " + Text.shortId(encounter.id()))).toList();
        Reply.pages(context.getSource().getSender(), "Encounters", lines, page, "/burfinal list encounters");
        return Command.SINGLE_SUCCESS;
    }

    private int active(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var running = parts.encounters().running();
        Reply.title(sender, "Active fights (" + running.size() + ")");
        for (var encounter : running) {
            var at = encounter.main() == null ? encounter.view().world().asString() : place(encounter.main().location());
            sender.sendMessage(Component.text("  ").append(entry(encounter.id().toString(), Component.text(Text.shortId(encounter.definition().id())),
                    encounter.state().name().toLowerCase(java.util.Locale.ROOT) + ", " + encounter.players() + " players, " + at, "/burfinal info " + encounter.id())));
        }
        return Command.SINGLE_SUCCESS;
    }

    private int schedules(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var all = parts.schedules().status();
        Reply.title(sender, "Schedules (" + all.size() + ")");
        for (var status : all) {
            var next = status.next() == 0 ? "not planned yet" : status.next() <= System.currentTimeMillis() ? "possible now" : "in " + Text.duration(status.next() - System.currentTimeMillis());
            Reply.line(sender, Text.shortId(status.definition().id()), next + (status.failure().isEmpty() ? "" : ", last try: " + status.failure()));
        }
        return Command.SINGLE_SUCCESS;
    }

    static String place(Location location) {
        return location.getBlockX() + " " + location.getBlockY() + " " + location.getBlockZ() + " in " + location.getWorld().getKey();
    }

    private int info(CommandContext<CommandSourceStack> context) {
        var sender = context.getSource().getSender();
        var target = StringArgumentType.getString(context, "target").strip();
        var boss = parts.content().get().bosses().get(target.contains(":") ? target : Node.NAMESPACE + ":" + target);
        var running = meant(target);
        if (boss == null && running.isEmpty()) {
            Reply.problem(sender, "There is no boss and no active fight " + target + ".");
            return 0;
        }
        if (boss != null) {
            Reply.title(sender, Text.plain(boss.name()));
            Reply.line(sender, "ID", boss.id());
            Reply.line(sender, "Kind", boss.category().name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '));
            Reply.line(sender, "Creature", boss.entity().type().key().value());
            Reply.line(sender, "Health", Text.number(boss.health()));
            Reply.line(sender, "Phases", String.join(", ", boss.phases().stream().map(phase -> phase.id()).toList()));
            Reply.line(sender, "Skills", String.join(", ", boss.allSkills().stream().map(Text::shortId).sorted().toList()));
            if (boss.rewards() != null) {
                Reply.line(sender, "Rewards", Text.shortId(boss.rewards()));
            }
        }
        for (var encounter : running) {
            details(sender, encounter);
        }
        return Command.SINGLE_SUCCESS;
    }

    private static void details(CommandSender sender, Encounter encounter) {
        Reply.title(sender, "Fight " + Text.shortId(encounter.definition().id()));
        Reply.line(sender, "ID", encounter.id());
        Reply.line(sender, "State", encounter.state() + (encounter.progress().isEmpty() ? "" : ", " + encounter.progress()));
        if (encounter.site() != null) {
            Reply.line(sender, "Structure", encounter.site().id());
        }
        for (var boss : encounter.bosses()) {
            Reply.line(sender, Text.plain(boss.definition().name()), Text.number(boss.health()) + "/" + Text.number(boss.maxHealth()) + " health, phase " + boss.phases().current().id()
                    + ", " + boss.state() + ", " + boss.thinking() + ", " + place(boss.location()));
        }
        for (var part : encounter.view().participants().entrySet()) {
            var player = org.bukkit.Bukkit.getPlayer(part.getKey());
            var value = part.getValue();
            Reply.line(sender, player == null ? part.getKey().toString() : player.getName(), Math.round(value.share() * 100) + "% share, " + Text.number(value.damage()) + " damage, "
                    + value.seconds() + " s" + (value.eligible() ? "" : ", not enough for a reward yet"));
        }
    }

    private int give(CommandContext<CommandSourceStack> context, int amount, Player player) {
        var sender = context.getSource().getSender();
        if (player == null) {
            return 0;
        }
        var id = id(context, "item");
        var item = parts.content().get().items().custom().get(id);
        if (item == null) {
            Reply.problem(sender, "There is no item " + id + ".");
            return 0;
        }
        player.getInventory().addItem(item.create(amount)).values().forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        parts.audit().record(sender, "give", player.getName(), amount + " " + id);
        Reply.ok(sender, "Gave " + amount + " " + Text.shortId(id) + " to " + player.getName() + ".");
        return Command.SINGLE_SUCCESS;
    }
}
