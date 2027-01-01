package burfinal.check;

import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Starts the game test server of Minecraft 1.21.11 with structures and a chosen seed. Used by check_worldgen.py.
 *
 * <p>The game test server always generates its worlds with seed 0 and without structures, and has no option for either.
 */
class WorldgenCheck {

    /** The obfuscated name of GameTestServer in the 1.21.11 client. */
    private static final String GAME_TEST_SERVER = "th";

    public static void main(String[] arguments) throws Exception {
        // Minecraft sends System.out to its log, which no longer exists when the program ends.
        var out = System.out;
        // SharedConstants and Bootstrap: Minecraft has to prepare its registries before the server class can be used.
        Class.forName("w").getMethod("a").invoke(null);
        Class.forName("amv").getMethod("a").invoke(null);
        var options = worldOptions(Class.forName(GAME_TEST_SERVER));
        for (Field field : options.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            field.setAccessible(true);
            if (field.getType() == long.class) {
                field.setLong(options, Long.parseLong(arguments[0]));
            } else if (field.getType() == boolean.class) {
                // The first of the two switches is for structures, the second for the bonus chest.
                field.setBoolean(options, true);
                break;
            }
        }
        System.out.println("CHECK options " + options.getClass().getMethod("c").invoke(options) + " "
                + options.getClass().getMethod("d").invoke(options));
        if (Boolean.getBoolean("MC_DEBUG_FEATURE_COUNT")) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> printFeatures(out)));
        }
        var rest = (Object) Arrays.copyOfRange(arguments, 1, arguments.length);
        Class.forName("net.minecraft.gametest.Main").getMethod("main", String[].class).invoke(null, rest);
    }

    /** Minecraft counts the features that it has placed if one asks for it, but only shows the numbers in its debug log. */
    private static void printFeatures(PrintStream out) {
        try {
            // FeatureCountTracker, and its counts by world.
            var counts = Class.forName("exy").getDeclaredField("b");
            counts.setAccessible(true);
            var worlds = (Map<?, ?>) call(counts.get(null), "asMap");
            var placedFeatures = Class.forName("mj").getField("bp").get(null);
            for (var world : worlds.entrySet()) {
                var registries = call(world.getKey(), "J_");
                var lookup = Class.forName("jr").getMethod("f", Class.forName("amt"));
                var registry = lookup.invoke(registries, placedFeatures);
                for (var entry : ((Map<?, ?>) call(world.getValue(), "a")).entrySet()) {
                    var feature = (Optional<?>) call(entry.getKey(), "b");
                    if (feature.isPresent()) {
                        var key = (Optional<?>) Class.forName("jq").getMethod("d", Object.class).invoke(registry, feature.get());
                        out.println("FEATURE " + entry.getValue() + " " + (key.isPresent() ? call(key.get(), "a") : "unknown"));
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            exception.printStackTrace(out);
        }
        out.flush();
    }

    private static Object call(Object object, String name) throws ReflectiveOperationException {
        var method = object instanceof Record ? object.getClass().getDeclaredMethod(name) : object.getClass().getMethod(name);
        method.setAccessible(true);
        return method.invoke(object);
    }

    /** The only constant of the server that has a seed and two switches. */
    private static Object worldOptions(Class<?> server) throws IllegalAccessException {
        for (Field field : server.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
                continue;
            }
            var kinds = Arrays.stream(field.getType().getDeclaredFields())
                    .filter(inner -> !Modifier.isStatic(inner.getModifiers())).map(Field::getType).toList();
            if (kinds.size() >= 3 && kinds.subList(0, 3).equals(List.of(long.class, boolean.class, boolean.class))) {
                field.setAccessible(true);
                return field.get(null);
            }
        }
        throw new IllegalStateException("The world options were not found. This only works with Minecraft 1.21.11.");
    }
}
