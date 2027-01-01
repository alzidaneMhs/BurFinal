package io.github.azenenen.burfinal.command;

import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.config.ContentLoader;
import io.github.azenenen.burfinal.discovery.Discoveries;
import io.github.azenenen.burfinal.discovery.Explorer;
import io.github.azenenen.burfinal.dungeon.Dungeons;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.guide.Guide;
import io.github.azenenen.burfinal.guide.Tracker;
import io.github.azenenen.burfinal.integration.Integrations;
import io.github.azenenen.burfinal.loot.LootService;
import io.github.azenenen.burfinal.model.Models;
import io.github.azenenen.burfinal.model.ResourcePacks;
import io.github.azenenen.burfinal.reward.Rewards;
import io.github.azenenen.burfinal.spawn.Schedules;
import io.github.azenenen.burfinal.storage.Database;
import io.github.azenenen.burfinal.structure.Locator;
import io.github.azenenen.burfinal.structure.Restorer;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.structure.StructurePlacer;
import io.github.azenenen.burfinal.worldgen.EmbeddedPack;
import io.github.azenenen.burfinal.worldgen.WorldAccess;
import io.github.azenenen.burfinal.worldgen.WorldgenInspector;
import io.github.azenenen.burfinal.util.Timings;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import org.bukkit.plugin.Plugin;

/**
 * What the commands work with.
 *
 * @param reload reads all files again. The result says whether the new ones are used
 */
public record Parts(Plugin plugin, Supplier<Content> content, Supplier<ContentLoader.Result> reload, Encounters encounters, Sites sites, StructurePlacer placer, Restorer restorer, Locator locator,
                    Dungeons dungeons, LootService loot, Rewards rewards, Discoveries discoveries, Explorer explorer, Guide guide, Tracker tracker, Schedules schedules, Models models, ResourcePacks packs,
                    Integrations integrations, Database database, EmbeddedPack pack, WorldgenInspector worldgen, WorldAccess worlds, AuditLog audit, Timings timings, Executor mainThread) {}
