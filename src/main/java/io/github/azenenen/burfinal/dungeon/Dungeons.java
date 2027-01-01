package io.github.azenenen.burfinal.dungeon;

import io.github.azenenen.burfinal.api.EncounterState;
import io.github.azenenen.burfinal.api.event.EncounterEndEvent;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.spawn.SafeSpot;
import io.github.azenenen.burfinal.storage.Database;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.util.Text;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.slf4j.Logger;

/** Welcomes players at the entrance of a dungeon, begins its fight, and remembers who has finished it. */
public final class Dungeons implements Listener {

    private final Supplier<Content> content;
    private final Encounters encounters;
    private final Sites sites;
    private final Database database;
    private final Executor mainThread;
    private final Logger logger;
    private final Map<UUID, Set<String>> inside = new HashMap<>();

    public Dungeons(Supplier<Content> content, Encounters encounters, Sites sites, Database database, Executor mainThread, Logger logger) {
        this.content = content;
        this.encounters = encounters;
        this.sites = sites;
        this.database = database;
        this.mainThread = mainThread;
        this.logger = logger;
    }

    public Optional<DungeonDefinition> of(Site site) {
        return content.get().dungeons().values().stream().filter(dungeon -> dungeon.structure().equals(site.blueprint().id())).findFirst();
    }

    /** Call this regularly for players who are in a building. */
    public void visit(Player player, Site site) {
        var dungeon = of(site).orElse(null);
        if (dungeon == null) {
            return;
        }
        if (!dungeon.marker().isEmpty() && !entrance(dungeon, site, player.getLocation())) {
            return;
        }
        if (inside.computeIfAbsent(player.getUniqueId(), id -> new HashSet<>()).add(site.id())) {
            lockout(player.getUniqueId(), dungeon.id()).thenAcceptAsync(until -> {
                if (player.isOnline() && site.contains(player.getLocation(), 32)) {
                    enter(player, site, dungeon, until);
                }
            }, mainThread).exceptionally(failure -> {
                logger.error("Whether {} can enter {} could not be read.", player.getName(), dungeon.id(), failure);
                return null;
            });
        }
    }

    private boolean entrance(DungeonDefinition dungeon, Site site, Location here) {
        return sites.turn(site, here.getWorld()).isPresent() && site.markers(here.getWorld(), dungeon.marker()).stream()
                .anyMatch(block -> block.getLocation().toCenterLocation().distanceSquared(here) <= dungeon.radius() * dungeon.radius());
    }

    /** Call this when a player is not in or near any building with this ID any more. */
    public void left(Player player, Set<String> here) {
        var known = inside.get(player.getUniqueId());
        if (known != null) {
            known.retainAll(here);
        }
    }

    private void enter(Player player, Site site, DungeonDefinition dungeon, long until) {
        player.showTitle(Title.title(dungeon.title(), dungeon.subtitle()));
        if (!dungeon.message().equals(Component.empty())) {
            player.sendMessage(dungeon.message());
        }
        if (dungeon.sound() != null) {
            player.playSound(Sound.sound(dungeon.sound(), Sound.Source.AMBIENT, 1, 1));
        }
        var left = until - System.currentTimeMillis();
        if (left > 0) {
            content.get().messages().send(player, "dungeon.finished", "time", Text.duration(left));
            return;
        }
        var definition = content.get().encounters().get(dungeon.encounter());
        var current = encounters.at(site);
        if (current.isPresent()) {
            // The fight is already going on, so this player joins it.
            content.get().messages().send(player, "dungeon.joined");
        } else if (definition != null && definition.trigger().entered()) {
            var wait = encounters.cooldown(site);
            if (wait > 0) {
                content.get().messages().send(player, "encounter.cooldown", "time", Text.duration(wait));
                return;
            }
            var start = encounters.start(definition, site, player);
            if (!start.started()) {
                player.sendMessage(start.problem());
            }
        }
    }

    private CompletableFuture<Long> lockout(UUID player, String dungeon) {
        return database.submit(sql -> sql.one("SELECT until FROM lockouts WHERE player = ? AND definition = ?", row -> row.getLong(1), player.toString(), "dungeon/" + dungeon)
                .orElse(0L));
    }

    @EventHandler
    public void onEnd(EncounterEndEvent event) {
        if (event.encounter().state() != EncounterState.COMPLETED) {
            return;
        }
        for (var dungeon : content.get().dungeons().values()) {
            if (dungeon.lockout() <= 0 || !dungeon.encounter().equals(event.encounter().definition())) {
                continue;
            }
            var until = System.currentTimeMillis() + dungeon.lockout();
            var players = event.encounter().participants().entrySet().stream().filter(entry -> entry.getValue().eligible()).map(entry -> entry.getKey().toString()).toList();
            database.submit(sql -> {
                for (var player : players) {
                    sql.run("INSERT INTO lockouts (player, definition, until) VALUES (?, ?, ?) ON CONFLICT (player, definition) DO UPDATE SET until = excluded.until", player,
                            "dungeon/" + dungeon.id(), until);
                }
                return null;
            }).exceptionally(failure -> {
                logger.error("Who has finished {} could not be saved.", dungeon.id(), failure);
                return null;
            });
        }
    }

    /** The building of a dungeon that is closest to a place, among those that somebody has found. */
    public Optional<Site> nearest(DungeonDefinition dungeon, Location from) {
        return sites.known().stream().filter(site -> site.blueprint().id().equals(dungeon.structure()) && site.world().equals(from.getWorld().getKey()))
                .min(java.util.Comparator.comparingDouble(site -> site.center(from.getWorld()).distanceSquared(from)));
    }

    /** A safe place at the entrance. The chunk has to be loaded. */
    public Optional<Location> entrance(DungeonDefinition dungeon, Site site, World world) {
        var wanted = site.center(world);
        if (sites.turn(site, world).isPresent()) {
            var marks = site.markers(world, dungeon.marker().isEmpty() ? "entrance" : dungeon.marker());
            if (!marks.isEmpty()) {
                wanted = marks.getFirst().getLocation().add(0.5, 1, 0.5);
            }
        }
        return SafeSpot.near(wanted, 0.6, 1.8, 8, 10, true, place -> true);
    }

    /** Everybody can start it again. */
    public CompletableFuture<Integer> forget(String dungeon) {
        return database.submit(sql -> sql.run("DELETE FROM lockouts WHERE definition = ?", "dungeon/" + dungeon));
    }

    /** Lets a player be greeted again, for the command. */
    public void again(List<Player> players, Site site) {
        for (var player : players) {
            var known = inside.get(player.getUniqueId());
            if (known != null) {
                known.remove(site.id());
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        inside.remove(event.getPlayer().getUniqueId());
    }
}
