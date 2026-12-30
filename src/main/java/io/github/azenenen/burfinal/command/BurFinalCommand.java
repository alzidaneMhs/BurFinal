package io.github.azenenen.burfinal.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.azenenen.burfinal.worldgen.WorldgenReport;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/** The command {@code /burfinal}. */
@SuppressWarnings("UnstableApiUsage")
public final class BurFinalCommand {

    public static final String WORLDGEN_STATUS = "burfinal.admin.worldgen.status";

    private BurFinalCommand() {}

    public static LiteralCommandNode<CommandSourceStack> create(Supplier<WorldgenReport> report) {
        return Commands.literal("burfinal")
                .requires(source -> source.getSender().hasPermission(WORLDGEN_STATUS))
                .then(Commands.literal("worldgen").then(Commands.literal("status").executes(context -> {
                    var sender = context.getSource().getSender();
                    sender.sendMessage(Component.text("BurFinal world generation", NamedTextColor.LIGHT_PURPLE));
                    report.get().lines().forEach(line -> sender.sendMessage(describe(line)));
                    return Command.SINGLE_SUCCESS;
                })))
                .build();
    }

    static Component describe(WorldgenReport.Line line) {
        var mark = switch (line.result()) {
            case OK -> Component.text("[OK] ", NamedTextColor.GREEN);
            case WARNING -> Component.text("[WARNING] ", NamedTextColor.YELLOW);
            case PROBLEM -> Component.text("[PROBLEM] ", NamedTextColor.RED);
        };
        return mark.append(Component.text(line.text(), NamedTextColor.GRAY));
    }
}
