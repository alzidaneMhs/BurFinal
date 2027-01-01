package io.github.azenenen.burfinal.integration;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.plugin.MockBukkitURLClassLoader;

/**
 * Another plugin from its real JAR. Its classes and files come from there first, and only the public APIs are shared with
 * BurFinal, as on a real server.
 */
final class OtherPlugin extends MockBukkitURLClassLoader {

    private static final Pattern SHARED = Pattern.compile("io\\.github\\.azenenen\\.(burcore|burpath|burenchant|akashic)\\.api\\..*");
    private static final String BURPATH = "io.github.azenenen.burpath.SimulatedBurPath";

    private final boolean replaced;

    private OtherPlugin(File jar, ServerMock server, PluginDescriptionFile description, File data) throws IOException {
        super(jar, ServerMock.class.getClassLoader(), server, description, data);
        replaced = description.getName().equals("BurPath");
    }

    /** Loads and starts a plugin from the folder {@code libs}. */
    static Plugin start(ServerMock server, String name) {
        var jar = switch (name) {
            case "BurCore", "BurPath" -> Path.of("libs", name + "-1.0.0.jar").toFile();
            default -> Path.of("libs", name + "-0.1.0.jar").toFile();
        };
        try (var file = new JarFile(jar)) {
            var description = new PluginDescriptionFile(file.getInputStream(file.getEntry("plugin.yml")));
            var loader = new OtherPlugin(jar, server, description, new File(server.getPluginManager().getParentTemporaryDirectory(), name));
            var plugin = (Plugin) loader.loadClass(loader.replaced ? BURPATH : description.getMain()).getConstructor().newInstance();
            server.getPluginManager().registerLoadedPlugin(plugin);
            plugin.onLoad();
            server.getPluginManager().enablePlugin(plugin);
            return plugin;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot start " + jar, exception);
        }
    }

    static List<String> all() {
        return List.of("BurCore", "BurPath", "BurEnchant", "Akashic");
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        synchronized (getClassLoadingLock(name)) {
            var loaded = findLoadedClass(name);
            if (loaded != null) {
                return loaded;
            }
            if (replaced && name.equals(BURPATH)) {
                try (var file = OtherPlugin.class.getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
                    var bytes = file.readAllBytes();
                    return defineClass(name, bytes, 0, bytes.length);
                } catch (IOException exception) {
                    throw new ClassNotFoundException(name, exception);
                }
            }
            return SHARED.matcher(name).matches() || findResource(name.replace('.', '/') + ".class") == null ? super.loadClass(name, resolve) : findClass(name);
        }
    }
}
