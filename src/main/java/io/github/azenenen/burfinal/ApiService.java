package io.github.azenenen.burfinal;

import io.github.azenenen.burfinal.api.ApiException;
import io.github.azenenen.burfinal.api.BossInfo;
import io.github.azenenen.burfinal.api.BossSnapshot;
import io.github.azenenen.burfinal.api.BurFinalApi;
import io.github.azenenen.burfinal.api.EncounterSnapshot;
import io.github.azenenen.burfinal.api.StructureInfo;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.discovery.Discoveries;
import io.github.azenenen.burfinal.discovery.Explorer;
import io.github.azenenen.burfinal.encounter.EncounterDefinition;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.util.Text;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/** What other plugins get when they ask for {@link BurFinalApi}. */
final class ApiService implements BurFinalApi {

    private static final Pattern EVENT = Pattern.compile("[A-Za-z0-9_.-]{1,64}");

    private final Supplier<Content> content;
    private final Encounters encounters;
    private final Sites sites;
    private final Discoveries discoveries;

    ApiService(Supplier<Content> content, Encounters encounters, Sites sites, Discoveries discoveries) {
        this.content = content;
        this.encounters = encounters;
        this.sites = sites;
        this.discoveries = discoveries;
    }

    private static void check() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("The API of BurFinal can only be used on the main thread");
        }
    }

    @Override
    public Collection<BossInfo> bosses() {
        check();
        return content.get().bosses().values().stream().map(Encounters::info).toList();
    }

    @Override
    public Optional<BossInfo> boss(String id) {
        check();
        return Optional.ofNullable(content.get().bosses().get(id)).map(Encounters::info);
    }

    @Override
    public Collection<String> encounters() {
        check();
        return content.get().encounters().keySet();
    }

    private Optional<StructureInfo> info(String id) {
        var definition = content.get().structures().get(id);
        var blueprint = sites.blueprints().get(id);
        return definition == null || blueprint == null ? Optional.empty() : Optional.of(Explorer.info(definition, blueprint));
    }

    @Override
    public Collection<StructureInfo> structures() {
        check();
        return content.get().structures().keySet().stream().map(this::info).flatMap(Optional::stream).toList();
    }

    @Override
    public Optional<StructureInfo> structure(String id) {
        check();
        return info(id);
    }

    @Override
    public Optional<StructureInfo> structureAt(Location location) {
        check();
        if (!location.isChunkLoaded()) {
            return Optional.empty();
        }
        return sites.in(location.getChunk()).stream().filter(site -> site.contains(location, 0)).findFirst().map(Site::blueprint).flatMap(blueprint -> info(blueprint.id()));
    }

    @Override
    public Collection<BossSnapshot> activeBosses() {
        check();
        return encounters.bosses().stream().map(boss -> boss.encounter().view(boss)).toList();
    }

    @Override
    public Optional<BossSnapshot> activeBoss(UUID id) {
        check();
        return encounters.bosses().stream().filter(boss -> boss.id().equals(id)).findFirst().map(boss -> boss.encounter().view(boss));
    }

    @Override
    public Optional<BossSnapshot> bossOf(Entity entity) {
        check();
        return encounters.listener().boss(entity).map(boss -> boss.encounter().view(boss));
    }

    @Override
    public Collection<EncounterSnapshot> activeEncounters() {
        check();
        return encounters.running().stream().filter(encounter -> encounter.state().running()).map(encounter -> encounter.view()).toList();
    }

    @Override
    public Optional<EncounterSnapshot> activeEncounter(UUID id) {
        check();
        return encounters.byId(id).map(encounter -> encounter.view());
    }

    @Override
    public Optional<EncounterSnapshot> encounterOf(Player player) {
        check();
        return encounters.running().stream().filter(encounter -> encounter.state().running() && encounter.takesPart(player.getUniqueId())).findFirst()
                .map(encounter -> encounter.view());
    }

    @Override
    public boolean hasDiscovered(Player player, String structure) {
        check();
        return discoveries.has(player.getUniqueId(), Discoveries.Kind.STRUCTURE, structure);
    }

    @Override
    public EncounterSnapshot spawnBoss(String boss, Location location) throws ApiException {
        check();
        Objects.requireNonNull(location.getWorld(), "The location has no world");
        if (!content.get().bosses().containsKey(boss)) {
            throw new IllegalArgumentException("There is no boss " + boss);
        }
        var start = encounters.start(EncounterDefinition.simple(boss, EncounterDefinition.Trigger.SCRIPTED, null), location.clone(), null);
        if (!start.started()) {
            throw new ApiException(Text.plain(start.problem()));
        }
        return start.encounter().view();
    }

    @Override
    public boolean cancelEncounter(UUID id) {
        check();
        return encounters.stop(id, "another plugin");
    }

    @Override
    public boolean triggerEvent(UUID encounter, String name) {
        check();
        if (!EVENT.matcher(name).matches()) {
            throw new IllegalArgumentException("The name of an event consists of 1 to 64 letters, digits, hyphens, underscores and dots");
        }
        var found = encounters.byId(encounter).filter(one -> one.state().running());
        found.ifPresent(one -> one.event(name));
        return found.isPresent();
    }
}
