package io.github.azenenen.burfinal.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.papermc.paper.datapack.Datapack;
import io.papermc.paper.datapack.DatapackRegistrar;
import io.papermc.paper.datapack.DiscoveredDatapack;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.slf4j.helpers.NOPLogger;

@SuppressWarnings("UnstableApiUsage")
class EmbeddedPackTest {

    private interface Answer {
        Object discover(Object folder, String id) throws IOException;
    }

    private final List<Object> options = new ArrayList<>();

    /** A server that only knows how to discover a folder. */
    private DatapackRegistrar server(Answer answer) {
        return fake(DatapackRegistrar.class, (method, arguments) -> {
            assertEquals("discoverPack", method);
            assertEquals(3, arguments.length);
            @SuppressWarnings("unchecked")
            var configure = (Consumer<DatapackRegistrar.Configurer>) arguments[2];
            var self = new DatapackRegistrar.Configurer[1];
            self[0] = fake(DatapackRegistrar.Configurer.class, (option, values) -> {
                options.add(option + "=" + values[0]);
                return self[0];
            });
            configure.accept(self[0]);
            return answer.discover(arguments[0], (String) arguments[1]);
        });
    }

    private interface Call {
        Object run(String method, Object[] arguments) throws IOException;
    }

    private static <T> T fake(Class<T> type, Call call) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (proxy, method, arguments) -> call.run(method.getName(), arguments)));
    }

    private static DiscoveredDatapack found(String name) {
        return fake(DiscoveredDatapack.class, (method, arguments) -> switch (method) {
            case "getName" -> name;
            case "getCompatibility" -> Datapack.Compatibility.COMPATIBLE;
            default -> throw new AssertionError(method);
        });
    }

    @Test
    void remembersTheNameThatTheServerGives() {
        var pack = new EmbeddedPack();
        assertTrue(pack.problem().isPresent(), "nothing has been found yet");
        pack.discover(server((folder, id) -> {
            assertTrue(folder.toString().matches(".*burfinal_worldgen/?"), folder.toString());
            return found("BurFinal/" + id);
        }), NOPLogger.NOP_LOGGER);
        assertEquals(Optional.of("BurFinal/worldgen"), pack.name());
        assertEquals(Optional.empty(), pack.problem());
        assertEquals(List.of("autoEnableOnServerStart=true"), options);
    }

    @Test
    void problemsDoNotEscape() {
        var pack = new EmbeddedPack();
        pack.discover(server((folder, id) -> found("BurFinal/worldgen")), NOPLogger.NOP_LOGGER);

        pack.discover(server((folder, id) -> {
            throw new IOException("broken");
        }), NOPLogger.NOP_LOGGER);
        assertEquals(Optional.empty(), pack.name(), "the pack of an earlier attempt is gone");
        assertTrue(pack.problem().orElseThrow().contains("broken"));

        pack.discover(server((folder, id) -> null), NOPLogger.NOP_LOGGER);
        assertTrue(pack.problem().orElseThrow().contains("did not accept"));
    }

    /** The settings of the owner lie above the pack of the plugin. */
    @Test
    void theSettingsAreASecondPack() {
        var pack = new EmbeddedPack();
        var ids = new ArrayList<String>();
        pack.settings(Path.of("settings"), 3);
        pack.discover(server((folder, id) -> {
            ids.add(id + (folder instanceof Path ? " " + folder : ""));
            return found("BurFinal/" + id);
        }), NOPLogger.NOP_LOGGER);
        assertEquals(List.of("worldgen", "worldgen_settings settings"), ids);
        assertEquals(List.of("autoEnableOnServerStart=true", "autoEnableOnServerStart=true", "position=true"), options);
        assertEquals(3, pack.changes());
        assertEquals(Optional.of("BurFinal/worldgen"), pack.name());
    }

    @Test
    void skippedPackIsNeverHandedOver() {
        var pack = new EmbeddedPack();
        pack.skip("testing");
        pack.discover(server((folder, id) -> {
            throw new AssertionError("must not be called");
        }), NOPLogger.NOP_LOGGER);
        assertEquals(Optional.of("testing"), pack.problem());
        assertEquals(Optional.empty(), pack.name());
    }
}
