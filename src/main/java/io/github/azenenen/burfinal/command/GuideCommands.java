package io.github.azenenen.burfinal.command;

import static io.github.azenenen.burfinal.command.Arguments.id;
import static io.github.azenenen.burfinal.command.Arguments.literal;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

/** {@code guide} and {@code track}, for everybody. */
@SuppressWarnings("UnstableApiUsage")
final class GuideCommands {

    private final Parts parts;

    GuideCommands(Parts parts) {
        this.parts = parts;
    }

    void add(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(literal("guide", Permissions.GUIDE).executes(context -> {
            var player = BurFinalCommand.player(context.getSource());
            if (player == null) {
                return 0;
            }
            parts.guide().open(player);
            return Command.SINGLE_SUCCESS;
        }));
        // Only buildings with a fight. The others are for those who explore.
        root.then(literal("track", Permissions.TRACK).then(Commands.literal("stop").executes(this::stop))
                .then(id("structure", () -> parts.content().get().encounterByStructure().keySet()).executes(this::track)));
    }

    private int track(CommandContext<CommandSourceStack> context) {
        var player = BurFinalCommand.player(context.getSource());
        if (player == null) {
            return 0;
        }
        var structure = Arguments.id(context, "structure");
        if (parts.content().get().encounterOf(structure) == null) {
            parts.content().get().messages().send(player, "guide.track.unknown");
            return 0;
        }
        return parts.tracker().start(player, structure) ? Command.SINGLE_SUCCESS : 0;
    }

    private int stop(CommandContext<CommandSourceStack> context) {
        var player = BurFinalCommand.player(context.getSource());
        if (player == null) {
            return 0;
        }
        var stopped = parts.tracker().stop(player);
        parts.content().get().messages().send(player, stopped ? "guide.track.stopped" : "guide.track.nothing");
        return stopped ? Command.SINGLE_SUCCESS : 0;
    }
}
