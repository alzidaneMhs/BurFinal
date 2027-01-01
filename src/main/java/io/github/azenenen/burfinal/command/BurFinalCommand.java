package io.github.azenenen.burfinal.command;

import static io.github.azenenen.burfinal.command.Arguments.group;
import static io.github.azenenen.burfinal.command.Arguments.literal;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.azenenen.burfinal.api.BurFinalApi;
import io.github.azenenen.burfinal.config.ContentLoader;
import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** The command {@code /burfinal}, put together from its groups. */
@SuppressWarnings("UnstableApiUsage")
public final class BurFinalCommand {

    private record Help(String command, String permission, String text) {}

    private static final List<Help> HELP = List.of(
            new Help("guide", Permissions.GUIDE, "A book about what there is to do"),
            new Help("track <structure|stop>", Permissions.TRACK, "Show the way to a building with a boss"),
            new Help("journal", Permissions.JOURNAL, "What you have found"),
            new Help("rewards", Permissions.REWARDS, "Collect rewards that are waiting for you"),
            new Help("world enter <overworld|nether|end>", Permissions.WORLD_ENTER, "Go to a world of BurFinal"),
            new Help("world leave", Permissions.WORLD_LEAVE, "Go back to where you came from"),
            new Help("world create", Permissions.WORLD_CREATE, "How the worlds are created"),
            new Help("status", Permissions.STATUS, "The state of the plugin"),
            new Help("reload", Permissions.RELOAD, "Read all files again"),
            new Help("debug <on|off>", Permissions.DEBUG, "Detailed messages in the console"),
            new Help("list <bosses|active|encounters|schedules> [page]", Permissions.LIST, "Bosses, fights and schedules"),
            new Help("info <boss|fight>", Permissions.INFO, "Details about a boss or a fight"),
            new Help("spawn <boss> [x y z] [world]", Permissions.SPAWN, "Let a boss appear"),
            new Help("despawn <boss|fight|all>", Permissions.DESPAWN, "Remove bosses"),
            new Help("encounter <start|stop> <id>", Permissions.ENCOUNTER, "Start or stop a fight"),
            new Help("give <item> [amount] [player]", Permissions.GIVE, "Items of BurFinal"),
            new Help("structure list [dimension|world] [page]", Permissions.STRUCTURE_LIST, "Structures, or those found in a world"),
            new Help("structure info <structure>", Permissions.STRUCTURE_INFO, "Details about a structure"),
            new Help("structure locate <structure> [radius]", Permissions.STRUCTURE_LOCATE, "Search for a structure"),
            new Help("structure spawn <structure> [world] [x y z] [rotation] [preview]", Permissions.STRUCTURE_SPAWN, "Build a structure"),
            new Help("structure remove <instance>", Permissions.STRUCTURE_REMOVE, "Remove a structure that was built by a command"),
            new Help("structure repair", Permissions.STRUCTURE_REPAIR, "Make the building in which you stand whole again"),
            new Help("dungeon list", Permissions.DUNGEON_LIST, "All dungeons"),
            new Help("dungeon enter <dungeon> [player|party]", Permissions.DUNGEON_ENTER, "Go to the entrance of a dungeon"),
            new Help("dungeon reset <dungeon|instance>", Permissions.DUNGEON_RESET, "Make a dungeon new"),
            new Help("loot status [instance]", Permissions.LOOT_STATUS, "When chests are filled again"),
            new Help("loot reset <instance|profile>", Permissions.LOOT_RESET, "Fill chests at once"),
            new Help("discover <player> <structure>", Permissions.DISCOVER, "Count a structure as found"),
            new Help("biome <list|info|locate|reload>", Permissions.BIOME_LIST, "Biomes"),
            new Help("worldgen status", Permissions.WORLDGEN_STATUS, "Whether the world generation works"),
            new Help("worldgen validate", Permissions.WORLDGEN_VALIDATE, "Check everything of the world generation"));

    private BurFinalCommand() {}

    public static LiteralCommandNode<CommandSourceStack> create(Parts parts) {
        var root = Commands.literal("burfinal").requires(source -> Permissions.ALL.stream().anyMatch(permission -> source.getSender().hasPermission(permission.getName())))
                .executes(context -> help(parts, context.getSource().getSender()));
        root.then(literal("help", Permissions.HELP).executes(context -> help(parts, context.getSource().getSender())));
        root.then(literal("reload", Permissions.RELOAD).executes(context -> reload(parts, context.getSource().getSender())));
        root.then(literal("status", Permissions.STATUS).executes(context -> status(parts, context.getSource().getSender())));
        root.then(literal("debug", Permissions.DEBUG)
                .executes(context -> {
                    Reply.hint(context.getSource().getSender(), "Detailed messages are " + (parts.encounters().debug() ? "on" : "off") + ".");
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("on").executes(context -> debug(parts, context.getSource().getSender(), true)))
                .then(Commands.literal("off").executes(context -> debug(parts, context.getSource().getSender(), false))));
        new BossCommands(parts).add(root);
        new GuideCommands(parts).add(root);
        new DungeonCommands(parts).add(root);
        new WorldCommands(parts).add(root);
        root.then(new StructureCommands(parts).create("structure"));
        return root.build();
    }

    /** {@code /structure}, a shorter way to write {@code /burfinal structure}. */
    public static LiteralCommandNode<CommandSourceStack> structure(Parts parts) {
        return new StructureCommands(parts).create("structure").build();
    }

    private static int help(Parts parts, CommandSender sender) {
        Reply.title(sender, "BurFinal");
        var shown = HELP.stream().filter(help -> sender.hasPermission(help.permission())
                || help.permission().equals(Permissions.WORLD_ENTER) && parts.content().get().settings().guide().travel()).toList();
        for (var help : shown) {
            var name = help.command().split("[<\\[]")[0].strip();
            sender.sendMessage(Component.text("  ").append(Reply.link(Component.text("/burfinal " + help.command(), NamedTextColor.WHITE), "/burfinal " + name, "Write it into the chat"))
                    .append(Component.text(" - " + help.text(), NamedTextColor.GRAY)));
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int debug(Parts parts, CommandSender sender, boolean on) {
        parts.encounters().debug(on);
        parts.audit().record(sender, "debug", on ? "on" : "off", "done");
        Reply.ok(sender, on ? "The console now shows every step of a fight." : "Detailed messages are off.");
        return Command.SINGLE_SUCCESS;
    }

    static int reload(Parts parts, CommandSender sender) {
        var result = parts.reload().get();
        parts.audit().record(sender, "reload", "all files", result.problems().isEmpty() ? "done" : result.problems().size() + " problems");
        if (result.problems().isEmpty()) {
            Reply.ok(sender, "Read " + result.files() + " files. Fights that are going on keep the old settings.");
            Reply.hint(sender, "Where biomes and structures are generated is only read when the server starts.");
            return Command.SINGLE_SUCCESS;
        }
        Reply.problem(sender, "Nothing was changed, because there are problems. The old settings stay in use.");
        problems(sender, result);
        return 0;
    }

    private static void problems(CommandSender sender, ContentLoader.Result result) {
        result.problems().stream().limit(10).forEach(problem -> Reply.hint(sender, "  " + problem));
        if (result.problems().size() > 10) {
            Reply.hint(sender, "  ... and " + (result.problems().size() - 10) + " more, see the console");
        }
    }

    private static int status(Parts parts, CommandSender sender) {
        var build = ServerBuildInfo.buildInfo();
        Reply.title(sender, "BurFinal " + parts.plugin().getPluginMeta().getVersion());
        Reply.line(sender, "Server", build.brandName() + " " + build.minecraftVersionId() + " build " + (build.buildNumber().isPresent() ? build.buildNumber().getAsInt() : "unknown")
                + ", Java " + System.getProperty("java.version"));
        Reply.line(sender, "API", BurFinalApi.API_VERSION);
        var failures = parts.database().failures();
        var size = parts.database().file() == null ? 0 : size(parts.database().file());
        Reply.line(sender, "Storage", failures == 0 ? Component.text("SQLite, works, " + size / 1024 + " KB", NamedTextColor.GREEN)
                : Component.text("SQLite, " + failures + " errors since the start, see the console", NamedTextColor.RED));
        parts.integrations().statuses().forEach((name, status) -> Reply.line(sender, name, switch (status.state()) {
            case WORKS -> Component.text("works, " + status.detail(), NamedTextColor.GREEN);
            case NOT_INSTALLED -> Component.text("not installed", NamedTextColor.DARK_GRAY);
            case TURNED_OFF -> Component.text("turned off by " + status.detail(), NamedTextColor.YELLOW);
            case FAILED -> Component.text("does not work: " + status.detail(), NamedTextColor.RED);
        }));
        var report = parts.worldgen().inspect();
        Reply.line(sender, "World generation", report.healthy() ? Component.text("loaded", NamedTextColor.GREEN)
                : Component.text("has problems, see /burfinal worldgen status", NamedTextColor.RED));
        var counts = new ArrayList<String>();
        parts.content().get().counts().forEach((name, count) -> counts.add(count + " " + name));
        Reply.line(sender, "Files", String.join(", ", counts));
        Reply.line(sender, "Now", parts.encounters().bosses().size() + " bosses, " + parts.encounters().running().size() + " fights, " + parts.models().active() + " models, "
                + parts.sites().known().size() + " known structures");
        var total = parts.timings().total();
        Reply.line(sender, "Time per tick", String.format(Locale.ROOT, "%.2f ms, at most %.1f ms in the last minute. The whole server needs %.1f ms", total.average(), total.most(),
                parts.plugin().getServer().getAverageTickTime()));
        Reply.line(sender, "Most of it for", parts.timings().parts().stream().limit(3).map(time -> String.format(Locale.ROOT, "%s (%.2f ms, at most %.1f)", time.part(), time.average(), time.most()))
                .collect(Collectors.joining(", ")));
        if (!parts.encounters().results().isEmpty()) {
            Reply.line(sender, "Since the start", parts.encounters().results().toString().replaceAll("[{}]", "").replace('=', ' ').toLowerCase(Locale.ROOT));
        }
        var online = parts.plugin().getServer().getOnlinePlayers();
        if (!online.isEmpty()) {
            Reply.line(sender, "Boss models", parts.packs().users(online) + " of " + online.size() + " players have the resource pack");
        }
        if (!parts.packs().counts().isEmpty()) {
            Reply.line(sender, "Resource packs", parts.packs().counts().toString().replaceAll("[{}]", "").replace('=', ' ').toLowerCase(Locale.ROOT));
        }
        return Command.SINGLE_SUCCESS;
    }

    private static long size(java.nio.file.Path file) {
        try {
            return Files.size(file);
        } catch (java.io.IOException exception) {
            return 0;
        }
    }

    /** Commands that only make sense in the game. */
    static Player player(CommandSourceStack source) {
        if (source.getExecutor() instanceof Player player) {
            return player;
        }
        if (source.getSender() instanceof Player player) {
            return player;
        }
        Reply.problem(source.getSender(), "Only players can do this. From the console, name a player or a place.");
        return null;
    }
}
