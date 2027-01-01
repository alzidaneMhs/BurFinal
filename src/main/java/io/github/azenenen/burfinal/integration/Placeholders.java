package io.github.azenenen.burfinal.integration;

import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.discovery.Discoveries;
import io.github.azenenen.burfinal.discovery.Explorer;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.util.Text;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.bukkit.Server;
import org.bukkit.entity.Player;

/** Writes the texts for placeholders once a second, on the main thread. */
public final class Placeholders {

    static final Set<String> NAMES = Set.of("bosses", "encounters", "boss", "boss_health", "boss_health_percent", "boss_phase", "share", "structures_found", "structures_all",
            "biomes_found", "biomes_all", "structure");

    private final Supplier<Content> content;
    private final Server server;
    private final Encounters encounters;
    private final Discoveries discoveries;
    private final Explorer explorer;
    private final Sites sites;
    private volatile Map<UUID, Map<String, String>> written = Map.of();

    public Placeholders(Supplier<Content> content, Server server, Encounters encounters, Discoveries discoveries, Explorer explorer, Sites sites) {
        this.content = content;
        this.server = server;
        this.encounters = encounters;
        this.discoveries = discoveries;
        this.explorer = explorer;
        this.sites = sites;
    }

    Map<UUID, Map<String, String>> written() {
        return written;
    }

    public void write() {
        var bosses = String.valueOf(encounters.bosses().size());
        var fights = String.valueOf(encounters.running().size());
        var all = new HashMap<UUID, Map<String, String>>();
        for (var player : server.getOnlinePlayers()) {
            all.put(player.getUniqueId(), of(player, bosses, fights));
        }
        written = Map.copyOf(all);
    }

    private Map<String, String> of(Player player, String bosses, String fights) {
        var id = player.getUniqueId();
        var texts = new HashMap<String, String>();
        texts.put("bosses", bosses);
        texts.put("encounters", fights);
        texts.put("structures_found", String.valueOf(discoveries.count(id, Discoveries.Kind.STRUCTURE)));
        texts.put("structures_all", String.valueOf(content.get().structures().size()));
        texts.put("biomes_found", String.valueOf(discoveries.count(id, Discoveries.Kind.BIOME)));
        texts.put("biomes_all", String.valueOf(content.get().biomes().size()));
        explorer.inside(player).stream().findFirst().flatMap(sites::byId).map(site -> content.get().structures().get(site.blueprint().id()))
                .ifPresent(structure -> texts.put("structure", structure.plainName()));
        encounters.running().stream().filter(encounter -> encounter.takesPart(id)).findFirst().ifPresent(encounter -> {
            var boss = encounter.main();
            if (boss != null) {
                texts.put("boss", Text.plain(boss.definition().name()));
                texts.put("boss_health", Text.number(boss.health()));
                texts.put("boss_health_percent", String.valueOf((int) Math.ceil(boss.percent())));
                texts.put("boss_phase", String.valueOf(boss.phases().number()));
            }
            var part = encounter.view().participants().get(id);
            if (part != null) {
                texts.put("share", String.valueOf(Math.round(part.share() * 100)));
            }
        });
        return Map.copyOf(texts);
    }
}
