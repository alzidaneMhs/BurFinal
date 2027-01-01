package io.github.azenenen.burfinal.model;

import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.config.Node;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.slf4j.Logger;

/**
 * Puts the resource pack into the plugin folder, offers resource packs to players, and remembers who really has loaded them.
 * BurFinal does not host any file.
 */
public final class ResourcePacks implements Listener {

    /** {@code EXTERNAL}: something else sends it to everybody, for example server.properties, and BurFinal cannot see whether it has arrived. */
    public enum Policy { DISABLED, OPTIONAL, REQUIRED, EXTERNAL }

    public static final String FILE = "BurFinal-ResourcePack.zip";

    /** The pack that comes with BurFinal. */
    static final String INCLUDED = "burfinal:visuals";

    /** The plugin ResourcePackManager merges the packs of all plugins into one, which always has this ID. */
    static final UUID MERGED_ID = UUID.fromString("a1b2c3d4-e5f6-4a5b-8c9d-0e1f2a3b4c5d");
    static final String MERGED_FILE = "ResourcePackManager/output/ResourcePackManager_RSP.zip";
    /** Found in every pack that includes ours, with its version. */
    private static final Pattern MARK = Pattern.compile("assets/burfinal/items/pack_version_(\\d{1,6})\\.json");

    private static final Pattern SHA1 = Pattern.compile("[0-9a-fA-F]{40}");

    /**
     * An entry in {@code packs.yml}.
     *
     * @param version what is in the file at that address. Raise it together with the file
     * @param sha1    empty for the file that comes with BurFinal
     */
    public record Pack(String id, Policy policy, int version, String url, String sha1, Component prompt) {

        /** Whether BurFinal sends it to players. */
        boolean offered() {
            return policy == Policy.OPTIONAL || policy == Policy.REQUIRED;
        }

        static Pack read(String id, Node node) {
            var pack = new Pack(id, node.option("policy", Policy.class, Policy.DISABLED), node.whole("version", 1, 1, 100_000), node.text("url", ""), node.text("sha1", ""),
                    node.message("prompt", ""));
            if (pack.offered()) {
                if (!address(pack.url())) {
                    node.problem("url", "must be a complete address that begins with https:// or http://");
                }
                if (!SHA1.matcher(pack.sha1()).matches() && !(pack.sha1().isEmpty() && id.equals(INCLUDED))) {
                    node.problem("sha1", "must be the SHA-1 of the file, which are 40 characters from 0 to 9 and a to f");
                }
            }
            node.reportUnknown();
            return pack;
        }

        private static boolean address(String text) {
            try {
                var uri = new URI(text);
                return ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme())) && uri.getHost() != null;
            } catch (URISyntaxException exception) {
                return false;
            }
        }
    }

    public static Map<String, Pack> read(Node node) {
        var packs = new LinkedHashMap<String, Pack>();
        for (var key : node.keys()) {
            packs.put(Node.full(key), Pack.read(Node.full(key), node.child(key)));
        }
        return packs;
    }

    private final Supplier<Content> content;
    private final Logger logger;
    private final Consumer<Player> changed;
    /** For each player: which files they have loaded, and what is in them. */
    private final Map<UUID, Map<UUID, Held>> loaded = new HashMap<>();
    private final Map<PlayerResourcePackStatusEvent.Status, Integer> counts = new HashMap<>();
    private Path merged;
    private String includedHash = "";

    private record Held(String pack, int version) {}

    /** @param changed is told when a player can see more or less than before */
    public ResourcePacks(Supplier<Content> content, Logger logger, Consumer<Player> changed) {
        this.content = content;
        this.logger = logger;
        this.changed = changed;
    }

    /** Writes the included pack into the plugin folder, where the owner finds it. Replaces the one of an older BurFinal. */
    public void extract(Path folder, Supplier<InputStream> included) {
        merged = folder.resolveSibling(MERGED_FILE);
        try (var stream = included.get()) {
            if (stream == null) {
                logger.warn("{} is missing from the plugin JAR.", FILE);
                return;
            }
            var bytes = stream.readAllBytes();
            includedHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes));
            var target = folder.resolve(FILE);
            if (Files.notExists(target) || !Arrays.equals(Files.readAllBytes(target), bytes)) {
                Files.write(target, bytes);
            }
        } catch (IOException | NoSuchAlgorithmException exception) {
            logger.warn("{} could not be written into the plugin folder. Everything else works.", FILE, exception);
        }
    }

    private String hash(Pack pack) {
        return pack.sha1().isEmpty() ? includedHash : pack.sha1();
    }

    /** The same address and content always have the same ID, so the client does not load it twice. */
    UUID uuid(Pack pack) {
        return UUID.nameUUIDFromBytes((pack.id() + "/" + pack.version() + "/" + hash(pack)).getBytes(StandardCharsets.UTF_8));
    }

    public void offer(Player player) {
        for (var pack : content.get().packs().values()) {
            if (pack.offered() && !has(player, pack.id(), pack.version())) {
                player.addResourcePack(uuid(pack), pack.url(), HexFormat.of().parseHex(hash(pack)),
                        net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacySection().serialize(pack.prompt()), pack.policy() == Policy.REQUIRED);
            }
        }
    }

    /** Whether the client of a player has said that it uses the pack. */
    public boolean has(Player player, String pack, int version) {
        if (pack == null) {
            return false;
        }
        var known = content.get().packs().get(pack);
        return known != null && known.policy() == Policy.EXTERNAL && known.version() >= version
                || loaded.getOrDefault(player.getUniqueId(), Map.of()).values().stream().anyMatch(held -> held.pack().equals(pack) && held.version() >= version);
    }

    /** How many of these players see the models that come with BurFinal. */
    public long users(Collection<? extends Player> players) {
        return players.stream().filter(player -> has(player, INCLUDED, 1)).count();
    }

    /** How often each answer was given since the server has started. */
    public Map<PlayerResourcePackStatusEvent.Status, Integer> counts() {
        return Map.copyOf(counts);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        offer(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        loaded.remove(event.getPlayer().getUniqueId());
    }

    private static final Set<PlayerResourcePackStatusEvent.Status> FAILED = Set.of(PlayerResourcePackStatusEvent.Status.FAILED_DOWNLOAD,
            PlayerResourcePackStatusEvent.Status.INVALID_URL, PlayerResourcePackStatusEvent.Status.FAILED_RELOAD);

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent event) {
        if (MERGED_ID.equals(event.getID())) {
            // Whether it can be loaded is a matter of ResourcePackManager.
            answered(event, new Held(INCLUDED, event.getStatus() == PlayerResourcePackStatusEvent.Status.SUCCESSFULLY_LOADED ? versionInMerged() : 0));
            return;
        }
        for (var pack : content.get().packs().values()) {
            if (uuid(pack).equals(event.getID())) {
                answered(event, new Held(pack.id(), pack.version()));
                if (FAILED.contains(event.getStatus())) {
                    // A wrong SHA-1 also ends up here. The client does not tell the difference.
                    logger.warn("The resource pack {} could not be loaded by {}: {}. Check url and sha1 in packs.yml.", pack.id(), event.getPlayer().getName(),
                            event.getStatus());
                }
            }
        }
    }

    private void answered(PlayerResourcePackStatusEvent event, Held held) {
        counts.merge(event.getStatus(), 1, Integer::sum);
        var files = loaded.computeIfAbsent(event.getPlayer().getUniqueId(), id -> new HashMap<>());
        switch (event.getStatus()) {
            // It is on its way, but not used yet.
            case ACCEPTED, DOWNLOADED -> { }
            case SUCCESSFULLY_LOADED -> {
                files.put(event.getID(), held);
                changed.accept(event.getPlayer());
            }
            default -> {
                files.remove(event.getID());
                changed.accept(event.getPlayer());
            }
        }
    }

    /** Which version of our pack the owner has given to ResourcePackManager, or 0. */
    private int versionInMerged() {
        if (merged == null || Files.notExists(merged)) {
            return 0;
        }
        try (var zip = new ZipFile(merged.toFile())) {
            return zip.stream().map(entry -> MARK.matcher(entry.getName())).filter(Matcher::matches).mapToInt(match -> Integer.parseInt(match.group(1))).max().orElse(0);
        } catch (IOException exception) {
            logger.warn("{} could not be read, so BurFinal does not know whether its models are in it.", merged, exception);
            return 0;
        }
    }
}
