package io.papermc.paper.command.brigadier.argument;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import io.papermc.paper.command.brigadier.argument.resolvers.BlockPositionResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.FinePositionResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.math.Position;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.World;

/** The arguments of Minecraft that MockBukkit leaves out. It lies in this package, because the interface is only visible here. */
public final class SimulatedArguments extends VanillaArgumentProviderMock {

    private static final SimpleCommandExceptionType WRONG = new SimpleCommandExceptionType(() -> "wrong argument");

    private static String word(StringReader reader) {
        var start = reader.getCursor();
        while (reader.canRead() && reader.peek() != ' ') {
            reader.skip();
        }
        return reader.getString().substring(start, reader.getCursor());
    }

    private static double[] numbers(StringReader reader) throws CommandSyntaxException {
        var numbers = new double[3];
        for (int i = 0; i < 3; i++) {
            if (i > 0) {
                reader.expect(' ');
            }
            numbers[i] = reader.readDouble();
        }
        return numbers;
    }

    @Override
    public ArgumentType<Key> key() {
        return reader -> {
            var word = word(reader);
            if (!Key.parseable(word)) {
                throw WRONG.createWithContext(reader);
            }
            return Key.key(word);
        };
    }

    @Override
    public ArgumentType<World> world() {
        return reader -> {
            var word = word(reader);
            return Bukkit.getWorlds().stream().filter(world -> world.getKey().asString().equals(word)).findFirst().orElseThrow(() -> WRONG.createWithContext(reader));
        };
    }

    @Override
    public ArgumentType<FinePositionResolver> finePosition(boolean center) {
        return reader -> {
            var at = numbers(reader);
            return source -> Position.fine(at[0], at[1], at[2]);
        };
    }

    @Override
    public ArgumentType<BlockPositionResolver> blockPosition() {
        return reader -> {
            var at = numbers(reader);
            return source -> Position.block((int) at[0], (int) at[1], (int) at[2]);
        };
    }

    @Override
    public ArgumentType<PlayerSelectorArgumentResolver> players() {
        return player();
    }
}
