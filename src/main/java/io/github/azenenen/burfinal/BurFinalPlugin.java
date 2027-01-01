package io.github.azenenen.burfinal;

import io.github.azenenen.burfinal.api.BurFinalApi;
import io.github.azenenen.burfinal.arena.TemporaryBlocks;
import io.github.azenenen.burfinal.biome.BiomeDangers;
import io.github.azenenen.burfinal.command.AuditLog;
import io.github.azenenen.burfinal.command.BurFinalCommand;
import io.github.azenenen.burfinal.command.Parts;
import io.github.azenenen.burfinal.command.Permissions;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.config.ContentLoader;
import io.github.azenenen.burfinal.discovery.Discoveries;
import io.github.azenenen.burfinal.discovery.Explorer;
import io.github.azenenen.burfinal.dungeon.Dungeons;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.entity.EntityFactory;
import io.github.azenenen.burfinal.guide.Guide;
import io.github.azenenen.burfinal.guide.Signs;
import io.github.azenenen.burfinal.guide.Tracker;
import io.github.azenenen.burfinal.integration.Integrations;
import io.github.azenenen.burfinal.integration.Placeholders;
import io.github.azenenen.burfinal.item.ItemGuard;
import io.github.azenenen.burfinal.loot.LootListener;
import io.github.azenenen.burfinal.loot.LootService;
import io.github.azenenen.burfinal.model.Models;
import io.github.azenenen.burfinal.model.ResourcePacks;
import io.github.azenenen.burfinal.reward.Rewards;
import io.github.azenenen.burfinal.spawn.Schedules;
import io.github.azenenen.burfinal.storage.Database;
import io.github.azenenen.burfinal.structure.Blueprint;
import io.github.azenenen.burfinal.structure.Blueprints;
import io.github.azenenen.burfinal.structure.Grid;
import io.github.azenenen.burfinal.structure.Locator;
import io.github.azenenen.burfinal.structure.Restorer;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.structure.StructurePlacer;
import io.github.azenenen.burfinal.structure.Works;
import io.github.azenenen.burfinal.worldgen.EmbeddedPack;
import io.github.azenenen.burfinal.worldgen.WorldAccess;
import io.github.azenenen.burfinal.worldgen.WorldgenInspector;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.github.azenenen.burfinal.util.Timings;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.slf4j.Logger;

/** Creates all parts of the plugin and connects them. */
public class BurFinalPlugin extends JavaPlugin implements Listener {

    private final EmbeddedPack pack;
    private Integrations integrations;
    private volatile Content content;
    private ContentLoader loader;
    private Database database;
    private TemporaryBlocks blocks;
    private Encounters encounters;
    private LootService loot;
    private Models models;
    private Rewards rewards;
    private Schedules schedules;
    private Locator locator;
    private Works works;
    private Timings timings;
    private Explorer explorer;
    private Restorer restorer;
    private Tracker tracker;
    private Signs signs;
    private Placeholders placeholders;
    private WorldgenInspector worldgen;
    /** What other threads have for the main thread. A queue of its own, because the scheduler drops everything when the server stops. */
    private final Queue<Runnable> waiting = new ConcurrentLinkedQueue<>();
    private long tick;

    public BurFinalPlugin(EmbeddedPack pack) {
        this.pack = pack;
    }

    private boolean allows(String plugin) {
        var now = content;
        return now == null || !now.settings().disabledIntegrations().contains(plugin);
    }

    @Override
    public void onLoad() {
        integrations = new Integrations(this, getSLF4JLogger(), this::allows);
        integrations.load();
    }

    @Override
    public void onEnable() {
        Logger logger = getSLF4JLogger();
        var folder = getDataPath();
        try {
            var blueprints = Blueprints.load();
            loader = new ContentLoader(folder, blueprints);
            var result = loader.load();
            content = result.content();
            report(result);
            database = Database.open(folder.resolve("data/burfinal.db"));

            Executor mainThread = waiting::add;
            var grid = new Grid(pack::read);
            var sites = new Sites(grid, blueprints, database, logger);
            works = new Works(this);
            timings = new Timings(logger);
            var discoveries = new Discoveries(database, mainThread, logger);
            blocks = new TemporaryBlocks(database, logger);
            var packs = new ResourcePacks(this::content, logger, player -> models.refresh(player));
            packs.extract(folder, () -> BurFinalPlugin.class.getResourceAsStream("/" + ResourcePacks.FILE));
            models = new Models(this, this::content, packs);
            rewards = new Rewards(this::content, database, mainThread, getServer(), logger, integrations::item);
            encounters = new Encounters(this::content, database, mainThread, logger, new EntityFactory(logger), models, blocks, sites, rewards);
            loot = new LootService(this::content, database, mainThread, logger, integrations::item);
            var dungeons = new Dungeons(this::content, encounters, sites, database, mainThread, logger);
            schedules = new Schedules(this::content, encounters, database, mainThread, logger);
            var dangers = new BiomeDangers(this::content, encounters, schedules, logger);
            locator = new Locator(grid, sites, logger);
            restorer = new Restorer(sites, works, database, mainThread, site -> encounters.at(site).isPresent(), logger);
            tracker = new Tracker(this::content, getServer(), sites, encounters, new Tracker.Search() {
                @Override
                public boolean busy() {
                    return locator.busy();
                }

                @Override
                public void find(Location from, Blueprint structure, int radius, Consumer<Optional<Location>> done) {
                    locator.structure(from, structure, radius, done);
                }
            });
            signs = new Signs(this::content, getServer(), sites, encounters);
            var guide = new Guide(this::content, sites, discoveries, encounters, tracker);
            explorer = new Explorer(this::content, getServer(), sites, discoveries, encounters, dungeons, dangers, guide, restorer);
            placeholders = new Placeholders(this::content, getServer(), encounters, discoveries, explorer, sites);
            worldgen = new WorldgenInspector(getServer(), pack, blueprints.keySet());
            encounters.regions(integrations.regions());
            encounters.debug(content.settings().debug());
            dangers.regions(integrations.regions());

            blocks.restoreLeftovers();
            encounters.closeOld();
            schedules.load();
            sites.load().thenAcceptAsync(Runnable::run, mainThread).exceptionally(failure -> {
                logger.error("The known structures could not be read. They are found again when somebody goes there, but their progress is missing.", failure);
                return null;
            });

            Permissions.register(getServer().getPluginManager());
            var parts = new Parts(this, this::content, this::reload, encounters, sites, new StructurePlacer(sites, works, database, mainThread, logger), restorer, locator, dungeons, loot,
                    rewards, discoveries, explorer, guide, tracker, schedules, models, packs, integrations, database, pack, worldgen, new WorldAccess(getServer()), new AuditLog(database, logger), timings, mainThread);
            getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
                event.registrar().register(BurFinalCommand.create(parts), "BurFinal commands.", List.of("bf"));
                event.registrar().register(BurFinalCommand.structure(parts), "Structures of BurFinal.");
            });
            for (var listener : List.of(this, sites, blocks, packs, models, encounters.listener(), dungeons, dangers, explorer, integrations, new LootListener(loot, sites, encounters), new ItemGuard(),
                    restorer, guide)) {
                getServer().getPluginManager().registerEvents(listener, this);
            }
            getServer().getServicesManager().register(BurFinalApi.class, new ApiService(this::content, encounters, sites, discoveries), this, ServicePriority.Normal);
            integrations.enable(encounters, placeholders);
            // Players are already there if the plugin was enabled later than usual.
            getServer().getOnlinePlayers().forEach(player -> discoveries.load(player.getUniqueId()));
            getServer().getScheduler().runTaskTimer(this, this::tick, 1, 1);
        } catch (IOException | SQLException | RuntimeException exception) {
            logger.error("BurFinal cannot start. The worlds are not affected, but there are no bosses, dungeons or loot.", exception);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    private Content content() {
        return content;
    }

    private void report(ContentLoader.Result result) {
        var logger = getSLF4JLogger();
        result.problems().forEach(problem -> logger.error("{}", problem));
        if (result.problems().isEmpty()) {
            logger.info("Read {} files: {}.", result.files(), result.content().counts());
        } else {
            logger.error("{} problems in {} files. What they belong to is not used, everything else is.", result.problems().size(), result.failed());
        }
    }

    /** Reads all files again. The new content is only used if nothing is wrong with it. */
    private ContentLoader.Result reload() {
        var result = loader.load();
        if (result.problems().isEmpty()) {
            content = result.content();
            encounters.debug(content.settings().debug());
            schedules.reload();
            models.reload();
            // Which commands somebody sees can depend on the settings.
            getServer().getOnlinePlayers().forEach(org.bukkit.entity.Player::updateCommands);
        } else {
            result.problems().forEach(problem -> getSLF4JLogger().warn("{}", problem));
        }
        return result;
    }

    private void work() {
        // Only what is there now: something new waits for the next tick.
        for (int left = waiting.size(); left > 0; left--) {
            var task = waiting.poll();
            if (task == null) {
                return;
            }
            try {
                task.run();
            } catch (RuntimeException exception) {
                getSLF4JLogger().error("Something that had to wait has failed.", exception);
            }
        }
    }

    /** Rewards on their way to a player arrive, even if the server stops in the second in which a boss falls. */
    private void finishRewards() {
        var end = System.nanoTime() + 5_000_000_000L;
        while (rewards.busy() && System.nanoTime() < end) {
            work();
            LockSupport.parkNanos(1_000_000);
        }
        if (rewards.busy()) {
            getSLF4JLogger().error("The storage did not answer in time. Rewards of the last fight may be missing.");
        }
    }

    /** The only task that repeats itself. */
    private void tick() {
        timings.measure("answers of the storage", this::work);
        timings.measure("fights", encounters::tick);
        timings.measure("changed blocks", blocks::tick);
        timings.measure("discoveries", explorer::tick);
        timings.measure("repairs", () -> restorer.tick(getServer()));
        timings.measure("searches", locator::tick);
        timings.measure("building", works::tick);
        timings.measure("guide", () -> {
            tracker.tick();
            signs.tick();
        });
        timings.measure("schedules", () -> {
            if (tick % 20 == 0) {
                schedules.second();
                if (integrations.usesPlaceholders()) {
                    placeholders.write();
                }
            }
            if (tick % 1_200 == 0) {
                loot.announce();
            }
        });
        timings.next();
        tick++;
    }

    @Override
    public void onDisable() {
        if (encounters != null) {
            encounters.stopAll("the server stops");
        }
        if (rewards != null) {
            finishRewards();
        }
        if (models != null) {
            models.removeAll();
        }
        if (signs != null) {
            signs.removeAll();
        }
        if (works != null) {
            works.finish();
        }
        if (blocks != null) {
            blocks.restoreAll();
        }
        if (loot != null) {
            loot.close();
        }
        if (locator != null) {
            locator.stop();
        }
        Permissions.unregister(getServer().getPluginManager());
        if (database != null) {
            try {
                // Waits for everything that still has to be written.
                database.close();
            } catch (SQLException exception) {
                getSLF4JLogger().error("The database could not be closed.", exception);
            }
        }
    }

    /** Gives players what they have earned while they were away. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        getServer().getScheduler().runTaskLater(this, () -> {
            if (event.getPlayer().isOnline()) {
                rewards.claim(event.getPlayer(), true);
            }
        }, 40);
    }

    /** Every world is loaded at this point. */
    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        var report = worldgen.inspect();
        for (var line : report.lines()) {
            switch (line.result()) {
                case OK -> getComponentLogger().info("[OK] {}", line.text());
                case WARNING -> getComponentLogger().warn("[WARNING] {}", line.text());
                case PROBLEM -> getComponentLogger().error("[PROBLEM] {}", line.text());
            }
        }
        if (report.healthy()) {
            getComponentLogger().info("The world generation is loaded. That it looks right has to be checked in the game.");
        } else {
            getComponentLogger().error("The world generation does not work. Other parts of BurFinal are not affected.");
        }
    }
}
