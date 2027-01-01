package io.github.azenenen.burfinal.guide;

import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.encounter.EncounterDefinition;
import io.github.azenenen.burfinal.encounter.Stage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.kyori.adventure.text.Component;

/** What there is to do, worked out from the files: which building has which boss, what it asks for, and who drops that. Never written down twice. */
public final class Quests {

    /** Somebody who drops an item. @param place where they are found */
    public record Source(String boss, Component name, Component place) {}

    private final Content content;
    private final Map<String, List<Source>> sources = new LinkedHashMap<>();
    private final Map<String, Set<String>> uses = new LinkedHashMap<>();

    Quests(Content content) {
        this.content = content;
        for (var encounter : content.encounters().values()) {
            if (encounter.structure() != null) {
                needs(encounter).forEach(item -> uses.computeIfAbsent(item.id(), id -> new LinkedHashSet<>()).add(encounter.structure()));
            }
        }
        for (var item : uses.keySet()) {
            var from = new ArrayList<Source>();
            for (var boss : content.bosses().values()) {
                var table = boss.rewards() == null ? null : content.rewards().get(boss.rewards());
                if (table == null || table.guaranteed().stream().noneMatch(entry -> entry.item() != null && entry.item().item().equals(item))) {
                    continue;
                }
                place(boss.id()).ifPresent(place -> from.add(new Source(boss.id(), boss.name(), place)));
            }
            sources.put(item, List.copyOf(from));
        }
    }

    boolean of(Content now) {
        return content == now;
    }

    /** Every item that a fight asks for, in the order of its stages. */
    static List<Stage.Item> needs(EncounterDefinition encounter) {
        return encounter.stages().stream().map(Stage::item).filter(Objects::nonNull).toList();
    }

    /** Who drops an item. Empty for those that are found like anything else in Minecraft. */
    public List<Source> sources(String item) {
        return sources.getOrDefault(item, List.of());
    }

    /** The structures that ask for an item. */
    public Set<String> uses(String item) {
        return uses.getOrDefault(item, Set.of());
    }

    /** The building of a boss, or the biome through which it wanders. */
    private java.util.Optional<Component> place(String boss) {
        var building = content.encounters().values().stream().filter(encounter -> encounter.boss().equals(boss) && encounter.structure() != null)
                .map(encounter -> content.structures().get(encounter.structure())).filter(Objects::nonNull).findFirst();
        if (building.isPresent()) {
            return building.map(structure -> Component.text(structure.plainName()));
        }
        return content.biomes().values().stream().filter(biome -> biome.roaming().stream().anyMatch(rule -> rule.boss().equals(boss))).findFirst()
                .map(biome -> Component.text(biome.name()));
    }
}
