package io.github.azenenen.burfinal.integration;

import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.item.ItemEntry;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.slf4j.Logger;

/** Everything that has to do with other plugins. BurFinal works without any of them, and a mistake in one of them stays there. */
public final class Integrations implements Listener {

    /** How it is going with one plugin. */
    public enum State { WORKS, NOT_INSTALLED, TURNED_OFF, FAILED }

    public record Status(State state, String detail) {}

    private static final List<String> PLUGINS = List.of("BurCore", "BurPath", "BurEnchant", "Akashic", "WorldGuard", "PlaceholderAPI");

    private final Plugin plugin;
    private final Logger logger;
    private final Predicate<String> allowed;
    private final Map<String, Status> statuses = new LinkedHashMap<>();
    private final Set<String> complained = new HashSet<>();
    private Regions worldGuard;
    private Encounters encounters;
    private Placeholders placeholders;

    /** @param allowed whether config.yml allows a plugin at the moment, by its name in lowercase */
    public Integrations(Plugin plugin, Logger logger, Predicate<String> allowed) {
        this.plugin = plugin;
        this.logger = logger;
        this.allowed = allowed;
        PLUGINS.forEach(name -> statuses.put(name, new Status(State.NOT_INSTALLED, "")));
    }

    private boolean installed(String name) {
        return plugin.getServer().getPluginManager().getPlugin(name) != null;
    }

    private boolean enabled(String name) {
        return plugin.getServer().getPluginManager().isPluginEnabled(name);
    }

    /** Before any plugin is enabled. This is the only time at which WorldGuard accepts new flags. */
    public void load() {
        if (installed("WorldGuard")) {
            attempt("WorldGuard", () -> {
                worldGuard = WorldGuardHook.register();
                return "flags burfinal-bosses, burfinal-blocks and burfinal-hazards";
            });
        }
    }

    /** Connects everything that is there. The API of BurFinal has to be registered already. */
    public void enable(Encounters encounters, Placeholders placeholders) {
        this.encounters = encounters;
        this.placeholders = placeholders;
        encounters.sources(this::sources);
        PLUGINS.forEach(this::connect);
        statuses.forEach((name, status) -> {
            if (status.state() == State.WORKS) {
                logger.info("Works together with {} ({}).", name, status.detail());
            }
        });
    }

    private void connect(String name) {
        if (!enabled(name)) {
            if (!name.equals("WorldGuard") || worldGuard == null) {
                statuses.put(name, new Status(State.NOT_INSTALLED, ""));
            }
            return;
        }
        var version = plugin.getServer().getPluginManager().getPlugin(name).getPluginMeta().getVersion();
        switch (name) {
            case "BurCore" -> attempt(name, () -> {
                var api = BurCoreHook.connect(plugin, encounters, () -> allowed.test("burcore"));
                if (api == null) {
                    throw new IllegalStateException("version " + version + " does not offer an API that fits");
                }
                return "version " + version + ", API " + api;
            });
            case "BurPath" -> attempt(name, () -> service(BurPathHook.ready(), version));
            case "BurEnchant" -> attempt(name, () -> service(BurEnchantHook.ready(), version));
            case "Akashic" -> attempt(name, () -> service(AkashicHook.ready(), version));
            case "PlaceholderAPI" -> attempt(name, () -> {
                if (!new PlaceholderHook(plugin.getPluginMeta().getVersion(), () -> allowed.test("placeholderapi") ? placeholders.written() : Map.of()).register()) {
                    throw new IllegalStateException("the placeholders were not accepted");
                }
                return "version " + version;
            });
            default -> {
                // WorldGuard was already connected when the plugins were loaded.
            }
        }
    }

    private static String service(boolean ready, String version) {
        if (!ready) {
            throw new IllegalStateException("version " + version + " does not offer its API");
        }
        return "version " + version;
    }

    private interface Attempt {
        String run();
    }

    private void attempt(String name, Attempt attempt) {
        try {
            statuses.put(name, new Status(State.WORKS, attempt.run()));
        } catch (RuntimeException | LinkageError exception) {
            statuses.put(name, new Status(State.FAILED, String.valueOf(exception.getMessage())));
            logger.warn("{} is installed, but BurFinal cannot use it: {}. Everything else works as usual.", name, exception.toString());
        }
    }

    /** What the command shows. */
    public Map<String, Status> statuses() {
        var result = new LinkedHashMap<String, Status>();
        statuses.forEach((name, status) -> result.put(name, status.state() == State.WORKS && !allowed.test(name.toLowerCase(java.util.Locale.ROOT))
                ? new Status(State.TURNED_OFF, "integrations." + name.toLowerCase(java.util.Locale.ROOT) + " in config.yml") : status));
        return result;
    }

    private boolean works(String name) {
        return statuses.get(name).state() == State.WORKS && allowed.test(name.toLowerCase(java.util.Locale.ROOT));
    }

    /** Whether the texts for placeholders are needed. */
    public boolean usesPlaceholders() {
        return works("PlaceholderAPI");
    }

    private <T> T ask(String name, java.util.function.Supplier<T> question, T otherwise) {
        try {
            return question.get();
        } catch (RuntimeException | LinkageError exception) {
            if (complained.add(name)) {
                logger.error("{} did not answer. This is only reported once.", name, exception);
            }
            return otherwise;
        }
    }

    /** What takes part when a player hits: their Path, and the weapon and enchantments in their hand. Only used without BurCore. */
    private Set<String> sources(Player player) {
        var sources = new HashSet<String>();
        if (works("BurPath")) {
            ask("BurPath", () -> BurPathHook.path(player), Optional.<String>empty()).ifPresent(sources::add);
        }
        var hand = player.getInventory().getItemInMainHand();
        if (works("BurEnchant")) {
            ask("BurEnchant", () -> BurEnchantHook.on(hand), Set.<NamespacedKey>of()).forEach(key -> sources.add(key.toString()));
        }
        if (works("Akashic")) {
            ask("Akashic", () -> AkashicHook.weapon(hand), Optional.<NamespacedKey>empty()).ifPresent(key -> sources.add(key.toString()));
        }
        return sources;
    }

    /**
     * Creates an item of another plugin: {@code akashic:<weapon>}, {@code burenchant:<enchantment>/<level>}, or
     * {@code burenchant:random/<level or 0>/<rarity>}, where the rarity can be left out.
     */
    public Optional<ItemStack> item(String id) {
        var slash = id.lastIndexOf('/');
        if (id.startsWith("akashic:") && works("Akashic")) {
            return ask("Akashic", () -> Optional.ofNullable(NamespacedKey.fromString(id)).flatMap(AkashicHook::create), Optional.empty());
        }
        if (id.startsWith(ItemEntry.RANDOM_BOOK + "/") && works("BurEnchant")) {
            var parts = id.split("/");
            return ask("BurEnchant", () -> BurEnchantHook.anyBook(Integer.parseInt(parts[1]), parts.length > 2 ? parts[2] : null, ThreadLocalRandom.current()), Optional.empty());
        }
        if (id.startsWith("burenchant:") && slash > 0 && works("BurEnchant")) {
            return ask("BurEnchant", () -> Optional.ofNullable(NamespacedKey.fromString(id.substring(0, slash)))
                    .flatMap(key -> BurEnchantHook.book(key, Integer.parseInt(id.substring(slash + 1)))), Optional.empty());
        }
        return Optional.empty();
    }

    /** What regions allow. Follows config.yml, so it can be turned off while the server runs. */
    public Regions regions() {
        return new Regions() {
            private Regions now() {
                return worldGuard != null && works("WorldGuard") ? worldGuard : NONE;
            }

            @Override
            public boolean allowsBosses(Location location) {
                return ask("WorldGuard", () -> now().allowsBosses(location), true);
            }

            @Override
            public boolean allowsBlocks(Location location) {
                return ask("WorldGuard", () -> now().allowsBlocks(location), true);
            }

            @Override
            public boolean allowsHazards(Player player) {
                return ask("WorldGuard", () -> now().allowsHazards(player), true);
            }
        };
    }

    @EventHandler
    public void onEnable(PluginEnableEvent event) {
        var name = event.getPlugin().getName();
        if (encounters != null && statuses.containsKey(name)) {
            connect(name);
            if (name.equals("BurCore")) {
                // Both calculate at the same priority, and there the order of registration counts.
                HandlerList.unregisterAll(encounters.listener());
                plugin.getServer().getPluginManager().registerEvents(encounters.listener(), plugin);
            }
        }
    }

    /** What the other plugin has offered is gone by itself. Without BurCore, BurFinal calculates the damage alone again. */
    @EventHandler
    public void onDisable(PluginDisableEvent event) {
        var name = event.getPlugin().getName();
        if (statuses.containsKey(name)) {
            statuses.put(name, new Status(State.NOT_INSTALLED, "it was turned off"));
        }
    }
}
