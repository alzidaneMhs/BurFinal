package io.github.azenenen.burfinal.guide;

import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.structure.Blueprint;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.util.Text;
import io.github.azenenen.burfinal.worldgen.WorldgenKeys;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;

/** Shows players the way to a building, with an arrow and the distance above their hotbar. It never moves anybody. */
public final class Tracker {

    private static final int RADIUS = 12_000;
    private static final int EVERY = 10;

    /** Blocks from the middle at which a building counts as reached if the world does not know it yet. */
    private static final double REACHED = 12;
    private static final List<String> ARROWS = List.of("↑", "↗", "→", "↘", "↓", "↙", "←", "↖");

    /** Finds the closest building of a structure. That can take a while. */
    public interface Search {
        /** Whether there are too many searches already. */
        boolean busy();

        void find(Location from, Blueprint structure, int radius, Consumer<Optional<Location>> done);
    }

    private static final class Way {
        private final String structure;
        private Location to;
        private Site site;

        private Way(String structure) {
            this.structure = structure;
        }
    }

    private final Supplier<Content> content;
    private final Server server;
    private final Sites sites;
    private final Encounters encounters;
    private final Search search;
    private final Map<UUID, Way> ways = new HashMap<>();
    private final Map<UUID, Long> again = new HashMap<>();
    private int tick;

    public Tracker(Supplier<Content> content, Server server, Sites sites, Encounters encounters, Search search) {
        this.content = content;
        this.server = server;
        this.sites = sites;
        this.encounters = encounters;
        this.search = search;
    }

    private void say(Player player, String key, Object... values) {
        content.get().messages().send(player, "guide.track." + key, values);
    }

    /** What a structure is called. */
    private Component name(String structure) {
        var definition = content.get().structures().get(structure);
        return definition == null ? Component.text(Text.shortId(structure)) : definition.name();
    }

    /** Leads a player to the closest building of a structure. They are told if that is not possible. @return whether the search has begun */
    public boolean start(Player player, String structure) {
        var blueprint = sites.blueprints().get(structure);
        if (blueprint == null || !content.get().settings().guide().tracker()) {
            say(player, blueprint == null ? "unknown" : "turned-off");
            return false;
        }
        var id = player.getUniqueId();
        var current = ways.get(id);
        if (current != null && current.structure.equals(structure)) {
            say(player, current.to == null ? "searching" : "already", "structure", name(structure));
            return false;
        }
        var world = WorldgenKeys.WORLDS.get(blueprint.dimension());
        if (!player.getWorld().getKey().equals(world)) {
            say(player, "other-world", "structure", name(structure), "world", content.get().messages().text("guide.worlds." + blueprint.dimension()), "dimension", blueprint.dimension());
            return false;
        }
        var now = System.currentTimeMillis();
        var left = again.getOrDefault(id, 0L) - now;
        if (left > 0) {
            say(player, "wait", "time", Text.duration(left + 999));
            return false;
        }
        if (search.busy()) {
            say(player, "busy");
            return false;
        }
        again.put(id, now + content.get().settings().guide().cooldown());
        var way = new Way(structure);
        ways.put(id, way);
        say(player, "searching", "structure", name(structure));
        search.find(player.getLocation(), blueprint, RADIUS, found -> {
            // They may have left or changed their mind.
            if (ways.get(id) != way) {
                return;
            }
            if (found.isEmpty()) {
                ways.remove(id);
                say(player, "not-found", "structure", name(structure), "radius", RADIUS);
                return;
            }
            way.to = found.get();
            say(player, "found", "structure", name(structure), "distance", Math.round(flat(player.getLocation(), way.to)));
        });
        return true;
    }

    /** @return whether there was something to stop */
    public boolean stop(Player player) {
        return ways.remove(player.getUniqueId()) != null;
    }

    public void forget(UUID player) {
        ways.remove(player);
        again.remove(player);
    }

    /** The structure to which a player is on the way, or {@code null}. */
    public String goal(Player player) {
        var way = ways.get(player.getUniqueId());
        return way == null ? null : way.structure;
    }

    public void tick() {
        if (tick++ % EVERY != 0) {
            return;
        }
        for (var id : List.copyOf(ways.keySet())) {
            var player = server.getPlayer(id);
            var way = ways.get(id);
            if (player == null) {
                forget(id);
            } else if (way.to != null) {
                show(player, way);
            }
        }
    }

    private void show(Player player, Way way) {
        var here = player.getLocation();
        if (!here.getWorld().equals(way.to.getWorld())) {
            ways.remove(player.getUniqueId());
            say(player, "stopped");
            return;
        }
        if (way.site == null && way.to.isChunkLoaded()) {
            sites.near(way.to.getChunk()).orElse(List.of()).stream().filter(site -> site.blueprint().id().equals(way.structure)).findFirst().ifPresent(site -> {
                way.site = site;
                way.to = site.center(way.to.getWorld());
            });
        }
        if (way.site != null ? way.site.contains(here, 3) : flat(here, way.to) < REACHED) {
            ways.remove(player.getUniqueId());
            say(player, "arrived", "structure", name(way.structure));
            return;
        }
        // During a fight, what the boss does is more important.
        if (encounters.running().stream().noneMatch(encounter -> encounter.fighters().contains(player))) {
            var high = way.site == null ? 0 : (int) Math.round(way.to.getY() - here.getY());
            var level = Math.abs(high) < 8 ? "level" : high > 0 ? "above" : "below";
            content.get().messages().actionBar(player, "guide.track." + level, "arrow", arrow(here, way.to), "structure", name(way.structure), "distance",
                    Math.round(flat(here, way.to)), "blocks", Math.abs(high));
        }
    }

    private static double flat(Location from, Location to) {
        return Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ());
    }

    /** Where a place is, seen from somebody who looks ahead. */
    static String arrow(Location from, Location to) {
        var direction = Math.toDegrees(Math.atan2(from.getX() - to.getX(), to.getZ() - from.getZ()));
        return ARROWS.get(Math.floorMod(Math.round((direction - from.getYaw()) / 45), 8));
    }
}
