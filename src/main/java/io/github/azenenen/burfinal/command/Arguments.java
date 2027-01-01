package io.github.azenenen.burfinal.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.util.Text;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.kyori.adventure.key.Key;

/** What the commands have in common. */
@SuppressWarnings("UnstableApiUsage")
final class Arguments {

    private Arguments() {}

    /** A command that is only visible to those who may use it. */
    static LiteralArgumentBuilder<CommandSourceStack> literal(String name, String permission) {
        return Commands.literal(name).requires(source -> source.getSender().hasPermission(permission));
    }

    /** A group of commands that is visible to those who may use at least one of them. */
    static LiteralArgumentBuilder<CommandSourceStack> group(String name, String... permissions) {
        return Commands.literal(name).requires(source -> {
            for (var permission : permissions) {
                if (source.getSender().hasPermission(permission)) {
                    return true;
                }
            }
            return false;
        });
    }

    /** An ID of BurFinal. The namespace can be left out. */
    static RequiredArgumentBuilder<CommandSourceStack, Key> id(String name, Supplier<Collection<String>> all) {
        return Commands.argument(name, ArgumentTypes.key()).suggests(suggest(context -> all.get()));
    }

    static String id(CommandContext<CommandSourceStack> context, String name) {
        return complete(context.getArgument(name, Key.class));
    }

    /** Minecraft puts its own namespace in front of an ID without one. */
    static String complete(Key key) {
        return key.namespace().equals(Key.MINECRAFT_NAMESPACE) ? Node.NAMESPACE + ":" + key.value() : key.asString();
    }

    static RequiredArgumentBuilder<CommandSourceStack, Integer> page() {
        return Commands.argument("page", IntegerArgumentType.integer(1, 1_000));
    }

    static int page(CommandContext<CommandSourceStack> context) {
        return IntegerArgumentType.getInteger(context, "page");
    }

    /** Suggests names that contain what was written so far. */
    static SuggestionProvider<CommandSourceStack> suggest(Function<CommandContext<CommandSourceStack>, Collection<String>> all) {
        return (context, builder) -> {
            var written = Text.shortId(builder.getRemaining().toLowerCase(Locale.ROOT));
            var complete = builder.getRemaining().contains(":");
            all.apply(context).stream().filter(name -> Text.shortId(name).toLowerCase(Locale.ROOT).contains(written)).sorted().limit(200)
                    .forEach(name -> builder.suggest(complete ? name : Text.shortId(name)));
            return builder.buildFuture();
        };
    }

    static SuggestionProvider<CommandSourceStack> suggest(Set<String> all) {
        return suggest(context -> all);
    }
}
