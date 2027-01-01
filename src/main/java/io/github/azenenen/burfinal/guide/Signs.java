package io.github.azenenen.burfinal.guide;

import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.util.Text;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

/**
 * Floating texts above everything that players can touch in a building. They can be seen through walls, so that nobody has to search a dark temple for its
 * altar. They only exist near players and are never saved.
 */
public final class Signs {

    /** Blocks from which a sign can be seen. */
    private static final double NEAR = 40;

    /** Chunks around a player in which buildings are looked for. */
    private static final int CHUNKS = 3;
    private static final int MOST = 200;
    private static final int EVERY = 20;

    private record Shown(TextDisplay display, Component text) {}

    private final Supplier<Content> content;
    private final Server server;
    private final Sites sites;
    private final Encounters encounters;
    private final Map<Block, Shown> shown = new HashMap<>();
    private int tick;

    public Signs(Supplier<Content> content, Server server, Sites sites, Encounters encounters) {
        this.content = content;
        this.server = server;
        this.sites = sites;
        this.encounters = encounters;
    }

    public void tick() {
        if (tick++ % EVERY != 0) {
            return;
        }
        var wanted = new LinkedHashMap<Block, Component>();
        if (content.get().settings().guide().signs()) {
            for (var player : server.getOnlinePlayers()) {
                near(player, wanted);
            }
        }
        shown.entrySet().removeIf(entry -> {
            if (wanted.containsKey(entry.getKey()) && entry.getValue().display().isValid()) {
                return false;
            }
            entry.getValue().display().remove();
            return true;
        });
        wanted.forEach((block, text) -> {
            var old = shown.get(block);
            if (old == null) {
                shown.put(block, new Shown(create(block, text), text));
            } else if (!old.text().equals(text)) {
                old.display().text(text);
                shown.put(block, new Shown(old.display(), text));
            }
        });
    }

    private void near(Player player, Map<Block, Component> wanted) {
        var world = player.getWorld();
        var here = player.getLocation();
        int x = here.getBlockX() >> 4;
        int z = here.getBlockZ() >> 4;
        var seen = new java.util.HashSet<Site>();
        for (int dx = -CHUNKS; dx <= CHUNKS; dx++) {
            for (int dz = -CHUNKS; dz <= CHUNKS; dz++) {
                if (world.isChunkLoaded(x + dx, z + dz)) {
                    for (var site : sites.near(world.getChunkAt(x + dx, z + dz)).orElse(List.of())) {
                        if (seen.add(site) && site.contains(here, NEAR) && sites.turn(site, world).isPresent()) {
                            texts(site, here, wanted);
                        }
                    }
                }
            }
        }
    }

    private void texts(Site site, Location here, Map<Block, Component> wanted) {
        var messages = content.get().messages();
        var wait = encounters.at(site).isPresent() ? 0 : encounters.cooldown(site);
        for (var place : encounters.touchable(site, here.getWorld())) {
            if (close(place.block(), here) && wanted.size() < MOST) {
                var name = messages.text("guide.places." + known(place.stage().marker()));
                var item = place.stage().item();
                wanted.put(place.block(), wait > 0 ? messages.text("guide.sign-quiet", "place", name, "time", Text.duration(wait))
                        : item == null ? messages.text("guide.sign", "place", name)
                        : messages.text("guide.sign-item", "place", name, "amount", item.amount(), "item", content.get().items().name(item.id())));
            }
        }
        if (content.get().guide().inscriptions().containsKey(site.blueprint().id())) {
            for (var block : site.markers(here.getWorld(), Guide.INSCRIPTION)) {
                if (close(block, here) && wanted.size() < MOST) {
                    wanted.putIfAbsent(block, messages.text("guide.sign", "place", messages.text("guide.places.relic")));
                }
            }
        }
    }

    /** The owner of the server can write encounters with other places. */
    static String known(String marker) {
        return switch (marker) {
            case "altar", "seal", "key", "bell", "relic" -> marker;
            default -> "other";
        };
    }

    private static boolean close(Block block, Location here) {
        return block.getLocation().toCenterLocation().distanceSquared(here) <= NEAR * NEAR;
    }

    private static TextDisplay create(Block block, Component text) {
        return block.getWorld().spawn(block.getLocation().add(0.5, 1.6, 0.5), TextDisplay.class, sign -> {
            sign.setPersistent(false);
            sign.text(text);
            sign.setBillboard(Display.Billboard.CENTER);
            sign.setSeeThrough(true);
            sign.setBrightness(new Display.Brightness(15, 15));
            sign.setViewRange((float) (NEAR / 64));
        });
    }

    public void removeAll() {
        shown.values().forEach(one -> one.display().remove());
        shown.clear();
    }
}
