package io.github.azenenen.burfinal;

import io.github.azenenen.burfinal.api.BurFinalApi;
import io.github.azenenen.burfinal.config.DefaultFiles;
import io.github.azenenen.burfinal.sim.Arena;
import io.github.azenenen.burfinal.sim.Lenient;
import io.github.azenenen.burfinal.sim.Sim;
import io.github.azenenen.burfinal.worldgen.EmbeddedPack;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.slf4j.event.Level;

/** A simulated server with BurFinal on it. What it simulates is not Minecraft: creatures neither move nor fight by themselves. */
public final class Game implements AutoCloseable {

    public final ServerMock server;
    public final Arena world;
    private final List<Arena> arenas = new ArrayList<>();
    public final BurFinalPlugin plugin;

    /** @param prepare can change files before the plugin reads them */
    public Game(Consumer<Path> prepare) {
        this(server -> {}, prepare);
    }

    /** @param others starts the plugins that are loaded before BurFinal */
    public Game(Consumer<ServerMock> others, Consumer<Path> prepare) {
        Logs.LINES.clear();
        Lenient.SKIPPED.clear();
        server = MockBukkit.mock(Lenient.create(Sim.class, new Class<?>[0]));
        world = arena("arena");
        others.accept(server);
        plugin = (BurFinalPlugin) server.getPluginManager().loadPlugin(BurFinalPlugin.class, new Object[] {new EmbeddedPack()});
        try {
            // On a real server the bootstrap does this before the plugin exists.
            DefaultFiles.install(plugin.getDataPath());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        prepare.accept(plugin.getDataPath());
        server.getPluginManager().enablePlugin(plugin);
        run(5);
    }

    public Game() {
        this(folder -> {});
    }

    public BurFinalApi api() {
        return server.getServicesManager().load(BurFinalApi.class);
    }

    /** Another world. */
    public final Arena arena(String name) {
        var arena = Lenient.create(Arena.class, new Class<?>[] {String.class}, name);
        server.addWorld(arena);
        arenas.add(arena);
        return arena;
    }

    /** From now on nothing moves in it. */
    public void leave(Arena arena) {
        arenas.remove(arena);
    }

    /** One of the parts of the plugin, or a part of a part. */
    @SuppressWarnings("unchecked")
    public <T> T part(String... names) {
        Object part = plugin;
        for (var name : names) {
            try {
                var field = (part == plugin ? BurFinalPlugin.class : part.getClass()).getDeclaredField(name);
                field.setAccessible(true);
                part = field.get(part);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalArgumentException(name, exception);
            }
        }
        return (T) part;
    }

    /** Goes on until something has happened that needs the database, for at most two real seconds. */
    public boolean until(BooleanSupplier done) {
        for (int i = 0; i < 400; i++) {
            if (done.getAsBoolean()) {
                return true;
            }
            run(1);
            try {
                Thread.sleep(5);
            } catch (InterruptedException exception) {
                throw new IllegalStateException(exception);
            }
        }
        return done.getAsBoolean();
    }

    /** Gives the database time to answer, where nothing is expected to happen. */
    public void settle() {
        for (int i = 0; i < 60; i++) {
            run(1);
            LockSupport.parkNanos(4_000_000);
        }
    }

    /** Lets time pass, and gives the threads of the database a chance to answer. */
    public void run(int ticks) {
        for (int i = 0; i < ticks; i++) {
            server.getScheduler().performOneTick();
            arenas.forEach(Arena::move);
        }
    }

    public Location ground(double x, double z) {
        return new Location(world, x, Arena.FLOOR, z);
    }

    public PlayerMock player(String name, double x, double z) {
        var player = Lenient.create(PlayerMock.class, new Class<?>[] {ServerMock.class, String.class, UUID.class}, server, name,
                UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)));
        Arena.attributes(player);
        server.addPlayer(player);
        player.teleport(ground(x, z));
        return player;
    }

    /** Every warning and error since the server has started. */
    public List<Logs.Line> complaints() {
        return Logs.LINES.stream().filter(line -> line.level().toInt() >= Level.WARN.toInt())
                // The tests run in several processes, and all of them clean up after the driver of the database.
                .filter(line -> !line.toString().contains("old native lib")).toList();
    }

    /** Turns the plugin off, as the server does before it stops. */
    public void stop() {
        server.getPluginManager().disablePlugin(plugin);
    }

    /** The files of the plugin as they are now, for the next start. */
    public Path keep(Path to) {
        try (var files = Files.walk(plugin.getDataPath())) {
            for (var file : files.toList()) {
                var target = to.resolve(plugin.getDataPath().relativize(file).toString());
                if (Files.isDirectory(file)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            return to;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Starts with files that were kept. */
    public static Game again(Path kept) {
        return new Game(folder -> {
            try (var files = Files.walk(kept)) {
                for (var file : files.filter(Files::isRegularFile).toList()) {
                    var target = folder.resolve(kept.relativize(file).toString());
                    Files.createDirectories(target.getParent());
                    Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        });
    }

    @Override
    public void close() {
        MockBukkit.unmock();
    }
}
