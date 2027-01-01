package io.github.azenenen.burfinal.discovery;

import io.github.azenenen.burfinal.api.StructureInfo;
import io.github.azenenen.burfinal.api.event.BiomeDiscoverEvent;
import io.github.azenenen.burfinal.api.event.StructureDiscoverEvent;
import io.github.azenenen.burfinal.biome.BiomeDefinition;
import io.github.azenenen.burfinal.biome.BiomeDangers;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.discovery.Discoveries.Kind;
import io.github.azenenen.burfinal.discovery.Discoveries.Visit;
import io.github.azenenen.burfinal.dungeon.Dungeons;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.guide.Guide;
import io.github.azenenen.burfinal.structure.Blueprint;
import io.github.azenenen.burfinal.structure.Restorer;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.structure.StructureDefinition;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.GameMode;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Looks where players are, a few of them in every tick. It only uses chunks that are loaded anyway. */
public final class Explorer implements Listener {

    /** Being right next to a building already counts as having found it. */
    private static final double MARGIN = 3;

    private final Supplier<Content> content;
    private final Server server;
    private final Sites sites;
    private final Discoveries discoveries;
    private final Encounters encounters;
    private final Dungeons dungeons;
    private final BiomeDangers dangers;
    private final Guide guide;
    private final Restorer restorer;
    private final Map<UUID, Set<String>> inside = new HashMap<>();
    private long tick;

    public Explorer(Supplier<Content> content, Server server, Sites sites, Discoveries discoveries, Encounters encounters, Dungeons dungeons, BiomeDangers dangers, Guide guide, Restorer restorer) {
        this.content = content;
        this.server = server;
        this.sites = sites;
        this.discoveries = discoveries;
        this.encounters = encounters;
        this.dungeons = dungeons;
        this.dangers = dangers;
        this.guide = guide;
        this.restorer = restorer;
    }

    public void tick() {
        var every = content.get().settings().discoveryEvery();
        for (var player : server.getOnlinePlayers()) {
            // Everybody has their own moment, so that a full server does not do all of this in the same tick.
            if (Math.floorMod(tick + player.getEntityId(), every) == 0 && player.getGameMode() != GameMode.SPECTATOR && !player.isDead()) {
                look(player, every);
            }
        }
        tick++;
    }

    private void look(Player player, int passed) {
        var place = player.getLocation();
        if (!discoveries.loaded(player.getUniqueId()) || !place.isChunkLoaded()) {
            return;
        }
        if (content.get().settings().repair()) {
            restorer.around(player);
        }
        guide.welcome(player);
        var here = new HashSet<String>();
        var before = inside(player);
        for (var site : sites.in(place.getChunk())) {
            if (site.contains(place, MARGIN)) {
                here.add(site.id());
                enter(player, site, !before.contains(site.id()));
            }
        }
        inside.put(player.getUniqueId(), here);
        dungeons.left(player, here);

        var biome = place.getBlock().getBiome().getKey();
        if (biome.getNamespace().equals(Node.NAMESPACE)) {
            var definition = content.get().biomes().get(biome.asString());
            if (definition != null) {
                enter(player, definition);
                dangers.stay(player, definition, passed);
                return;
            }
        }
        dangers.left(player);
    }

    /** The buildings in which a player was seen the last time. */
    public Set<String> inside(Player player) {
        return inside.getOrDefault(player.getUniqueId(), Set.of());
    }

    // --- Structures ---

    private void enter(Player player, Site site, boolean arrived) {
        var id = site.blueprint().id();
        var definition = content.get().structures().get(id);
        if (definition == null) {
            return;
        }
        var discovery = definition.discovery();
        // The structure counts, not the single building: the tenth watchtower is no discovery any more.
        var visit = discovery.enabled() ? discoveries.visit(player, Kind.STRUCTURE, id, discovery.repeatAfter()) : Visit.KNOWN;
        if (visit != Visit.KNOWN) {
            sites.save(site);
            show(player, discovery);
            content.get().messages().send(player, visit == Visit.FIRST ? "discovery.structure" : "discovery.structure-again", "structure", definition.name(), "tier",
                    Component.text(definition.tier().name().toLowerCase(java.util.Locale.ROOT), definition.tier().color()), "count",
                    discoveries.count(player.getUniqueId(), Kind.STRUCTURE), "all", content.get().structures().size());
        }
        if (visit == Visit.FIRST) {
            if (discovery.announce()) {
                server.getOnlinePlayers().stream().filter(other -> !other.equals(player)).forEach(other -> content.get().messages().send(other, "discovery.announcement", "player",
                        player.displayName(), "place", definition.name()));
            }
            new StructureDiscoverEvent(player, info(definition, site.blueprint()), site.center(player.getWorld())).callEvent();
        }
        if (arrived) {
            guide.arrive(player, site);
        }
        // A dungeon has its own entrance and begins its fight itself.
        if (dungeons.of(site).isPresent()) {
            dungeons.visit(player, site);
        } else if (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE) {
            encounters.visit(player, site, visit == Visit.FIRST);
        }
    }

    /** Counts a structure as found, for the command. @return whether it was new for the player */
    public boolean reveal(Player player, StructureDefinition definition) {
        if (discoveries.visit(player, Kind.STRUCTURE, definition.id(), 0) != Visit.FIRST) {
            return false;
        }
        show(player, definition.discovery());
        return true;
    }

    public static StructureInfo info(StructureDefinition definition, Blueprint blueprint) {
        return new StructureInfo(definition.id(), definition.name(), blueprint.dimension(), definition.tier().name(), blueprint.boss());
    }

    private void show(Player player, StructureDefinition.Discovery discovery) {
        player.showTitle(Title.title(discovery.title(), discovery.subtitle(), Title.Times.times(Duration.ofMillis(400), Duration.ofMillis(2_800), Duration.ofMillis(900))));
        if (discovery.sound() != null) {
            player.playSound(Sound.sound(discovery.sound(), Sound.Source.AMBIENT, 0.8f, 1));
        }
    }

    // --- Biomes ---

    private void enter(Player player, BiomeDefinition definition) {
        var discovery = definition.discovery();
        var visit = discovery.enabled() ? discoveries.visit(player, Kind.BIOME, definition.id(), discovery.repeatAfter()) : Visit.KNOWN;
        if (visit == Visit.KNOWN) {
            return;
        }
        show(player, discovery);
        if (visit == Visit.FIRST) {
            if (definition.experience() > 0) {
                player.giveExp(definition.experience(), true);
            }
            content.get().messages().send(player, "discovery.biome", "biome", definition.name(), "count", discoveries.count(player.getUniqueId(), Kind.BIOME), "all",
                    content.get().biomes().size());
            if (discovery.announce()) {
                server.getOnlinePlayers().stream().filter(other -> !other.equals(player)).forEach(other -> content.get().messages().send(other, "discovery.announcement", "player",
                        player.displayName(), "place", Component.text(definition.name())));
            }
            new BiomeDiscoverEvent(player, definition.id(), definition.name()).callEvent();
        }
    }

    // --- Players ---

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        discoveries.load(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        discoveries.unload(event.getPlayer().getUniqueId());
        inside.remove(event.getPlayer().getUniqueId());
        dangers.left(event.getPlayer());
    }
}
