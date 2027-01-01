package io.github.azenenen.burfinal.loot;

import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.item.Items;
import io.github.azenenen.burfinal.storage.Database;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.util.Chances;
import io.github.azenenen.burfinal.util.Text;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.slf4j.Logger;

/**
 * The chests of structures. What a player sees is not the content of the block but an inventory of the plugin, so nothing that
 * players own can ever be replaced. Every content is saved before anybody sees it, and after every change.
 */
public final class LootService {

    /** On every chest of a structure: which profile it belongs to. */
    public static final NamespacedKey PROFILE = new NamespacedKey(Node.NAMESPACE, "loot");
    private static final int SIZE = 27;

    /** One content that somebody looks at. */
    static final class Open implements InventoryHolder {
        private final String key;
        private final String site;
        private final String container;
        private final String owner;
        private final Block block;
        private Inventory inventory;
        private boolean changed;

        private Open(String key, String site, String container, String owner, Block block) {
            this.key = key;
            this.site = site;
            this.container = container;
            this.owner = owner;
            this.block = block;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private record Stored(long period, byte[] items) {}

    private record Found(Stored stored, Long since) {}

    /** What the command shows about a structure. */
    public record Status(String profile, String mode, long since, long next, int containers) {}

    private final Supplier<Content> content;
    private final Database database;
    private final Executor mainThread;
    private final Logger logger;
    private final Function<String, Optional<ItemStack>> weapons;
    private final Random random = new Random();
    private final Map<String, Open> open = new HashMap<>();
    private final Set<String> loading = new HashSet<>();
    private final Map<String, Long> announced = new HashMap<>();

    public LootService(Supplier<Content> content, Database database, Executor mainThread, Logger logger, Function<String, Optional<ItemStack>> weapons) {
        this.content = content;
        this.database = database;
        this.mainThread = mainThread;
        this.logger = logger;
        this.weapons = weapons;
    }

    /** The profile of a chest that belongs to a structure. */
    public static Optional<String> profileOf(Block block) {
        return block.getState(false) instanceof TileState state
                ? Optional.ofNullable(state.getPersistentDataContainer().get(PROFILE, PersistentDataType.STRING)) : Optional.empty();
    }

    /** Who shares a content. Teams of the scoreboard count as parties, because every party plugin can use them. */
    static String owner(LootProfile.Mode mode, Player player) {
        var team = mode == LootProfile.Mode.PER_PARTY ? player.getServer().getScoreboardManager().getMainScoreboard().getEntityTeam(player) : null;
        return switch (mode) {
            case SHARED -> "*";
            case PER_PARTY -> team == null ? player.getUniqueId().toString() : "team:" + team.getName();
            case PER_PLAYER -> player.getUniqueId().toString();
        };
    }

    /** Shows a player what is in a chest. */
    public void open(Player player, Block block, Site site, String profileId) {
        var profile = content.get().lootProfiles().get(profileId);
        if (profile == null) {
            logger.warn("The chest at {} {} {} belongs to the loot profile {}, which does not exist.", block.getX(), block.getY(), block.getZ(), profileId);
            content.get().messages().send(player, "loot.broken");
            return;
        }
        var container = block.getX() + "," + block.getY() + "," + block.getZ();
        // A chest that was not found as part of a structure still has a place of its own.
        var place = site == null ? block.getWorld().getKey() + "/" + container : site.id();
        var owner = owner(profile.mode(), player);
        var key = place + "|" + container + "|" + owner;
        var shown = open.get(key);
        if (shown != null) {
            view(player, shown);
            return;
        }
        if (!loading.add(key)) {
            return;
        }
        var scope = scope(profile, place);
        database.submit(sql -> new Found(
                sql.one("SELECT period, items FROM loot WHERE site = ? AND container = ? AND owner = ?", row -> new Stored(row.getLong(1), row.getBytes(2)),
                        place, container, owner).orElse(null),
                sql.one("SELECT since FROM loot_periods WHERE scope = ?", row -> row.getLong(1), scope).orElse(null)))
                .thenComposeAsync(found -> prepare(found, profile, scope, place, container, owner), mainThread)
                .whenCompleteAsync((prepared, failure) -> {
                    loading.remove(key);
                    if (failure != null) {
                        logger.error("The loot at {} could not be read or saved, so {} did not get any.", container, player.getName(), failure);
                        content.get().messages().send(player, "loot.broken");
                    } else if (player.isOnline() && player.getWorld().equals(block.getWorld()) && player.getLocation().distanceSquared(block.getLocation()) < 100) {
                        show(player, block, key, place, container, owner, profile, prepared);
                    }
                }, mainThread);
    }

    private record Prepared(ItemStack[] items, boolean fresh, long next) {}

    private static String scope(LootProfile profile, String place) {
        return profile.reset().mode() == LootProfile.ResetMode.INSTANCE ? place : profile.id();
    }

    private CompletableFuture<Prepared> prepare(Found found, LootProfile profile, String scope, String place, String container, String owner) {
        var now = System.currentTimeMillis();
        var zone = content.get().settings().timeZone();
        var start = Periods.start(profile.reset(), found.since(), now, zone);
        var next = Periods.end(profile.reset(), start, zone);
        if (found.stored() != null && found.stored().period() == start) {
            return CompletableFuture.completedFuture(new Prepared(ItemStack.deserializeItemsFromBytes(found.stored().items()), false, next));
        }
        var items = spread(roll(profile), SIZE, random);
        var bytes = ItemStack.serializeItemsAsBytes(items);
        return database.submit(sql -> {
            sql.run("INSERT INTO loot_periods (scope, since) VALUES (?, ?) ON CONFLICT (scope) DO UPDATE SET since = excluded.since", scope, start);
            return sql.run("INSERT INTO loot (site, container, owner, profile, period, created_at, items) VALUES (?, ?, ?, ?, ?, ?, ?) "
                    + "ON CONFLICT (site, container, owner) DO UPDATE SET profile = excluded.profile, period = excluded.period, "
                    + "created_at = excluded.created_at, items = excluded.items", place, container, owner, profile.id(), start, now, bytes);
        }).thenApply(rows -> new Prepared(items, true, next));
    }

    /** Rolls the items of a profile. */
    public List<ItemStack> roll(LootProfile profile) {
        var all = new ArrayList<ItemStack>();
        for (var rolls : profile.tables()) {
            var table = content.get().lootTables().get(rolls.table());
            if (table == null) {
                continue;
            }
            for (int left = rolls.rolls().whole(random); left > 0; left--) {
                pick(table).ifPresent(all::add);
            }
        }
        // On top of everything else, so that nobody without BurEnchant gets less.
        var books = profile.books() == null ? null : content.get().lootTables().get(profile.bookTable());
        if (books != null && random.nextDouble() * 100 < content.get().settings().books().get(profile.books())) {
            pick(books).ifPresent(all::add);
        }
        return all;
    }

    /** Without the plugin that an item comes from, something else is chosen. */
    private Optional<ItemStack> pick(LootTable table) {
        var item = Optional.<ItemStack>empty();
        for (int tries = 0; tries < 10 && item.isEmpty(); tries++) {
            var entry = Chances.pick(table.entries(), one -> one.weight(), random);
            item = entry == null ? item : entry.create(content.get().items(), random, weapons);
        }
        return item;
    }

    /** Puts items into random slots, as Minecraft does. What does not fit is left out. */
    static ItemStack[] spread(List<ItemStack> items, int size, Random random) {
        var slots = new ArrayList<Integer>();
        for (int slot = 0; slot < size; slot++) {
            slots.add(slot);
        }
        Collections.shuffle(slots, random);
        var result = new ItemStack[size];
        for (int i = 0; i < Math.min(size, items.size()); i++) {
            result[slots.get(i)] = items.get(i);
        }
        return result;
    }

    private void show(Player player, Block block, String key, String place, String container, String owner, LootProfile profile, Prepared prepared) {
        var messages = content.get().messages();
        var shown = open.get(key);
        if (shown == null) {
            shown = new Open(key, place, container, owner, block);
            shown.inventory = Bukkit.createInventory(shown, SIZE, messages.text("loot.title"));
            shown.inventory.setContents(prepared.items());
            open.put(key, shown);
        }
        view(player, shown);
        player.playSound(block.getLocation().toCenterLocation(), Sound.BLOCK_CHEST_OPEN, 0.6f, 1);
        if (prepared.fresh()) {
            var experience = profile.experience().whole(random);
            if (experience > 0) {
                player.giveExp(experience, true);
            }
        }
        if (prepared.next() != Long.MAX_VALUE && content.get().settings().notifyLoot()) {
            messages.actionBar(player, shown.inventory.isEmpty() ? "loot.empty-until" : "loot.refills-in", "time", Text.duration(prepared.next() - System.currentTimeMillis()));
        }
    }

    /**
     * Opening something closes what was open before. If that is the same content, it would count as closed although somebody looks
     * at it, and nothing that they take would be saved.
     */
    private static void view(Player player, Open shown) {
        if (!shown.inventory.getViewers().contains(player)) {
            player.openInventory(shown.inventory);
        }
    }

    /** Saves the content one tick after a change, so that many clicks are one change. */
    void changed(Open shown) {
        if (!shown.changed) {
            shown.changed = true;
            mainThread.execute(() -> save(shown));
        }
    }

    private void save(Open shown) {
        shown.changed = false;
        if (open.get(shown.key) != shown) {
            // It was reset in the meantime.
            return;
        }
        var items = ItemStack.serializeItemsAsBytes(shown.inventory.getContents());
        database.submit(sql -> sql.run("UPDATE loot SET items = ? WHERE site = ? AND container = ? AND owner = ?", items, shown.site, shown.container, shown.owner))
                .exceptionally(failure -> {
                    logger.error("The loot at {} could not be saved.", shown.container, failure);
                    return null;
                });
    }

    void closed(Open shown, Player player) {
        player.playSound(shown.block.getLocation().toCenterLocation(), Sound.BLOCK_CHEST_CLOSE, 0.6f, 1);
        save(shown);
        // The player who closes it still counts as a viewer.
        if (shown.inventory.getViewers().size() <= 1) {
            open.remove(shown.key);
        }
    }

    /**
     * Fills the chests of a structure or profile again.
     *
     * @param target the ID of a building or of a profile
     */
    public CompletableFuture<Integer> reset(String target) {
        for (var shown : List.copyOf(open.values())) {
            // Profiles are not known here, so for a profile everything that is open is closed.
            if (shown.site.equals(target) || content.get().lootProfiles().containsKey(target)) {
                open.remove(shown.key);
                List.copyOf(shown.inventory.getViewers()).forEach(viewer -> viewer.closeInventory());
            }
        }
        return database.submit(sql -> {
            sql.run("DELETE FROM loot_periods WHERE scope = ?", target);
            return sql.run("DELETE FROM loot WHERE site = ? OR profile = ?", target, target);
        });
    }

    /** What is known about the chests of a building. */
    public CompletableFuture<List<Status>> status(Site site) {
        var profiles = content.get().lootProfiles();
        var zone = content.get().settings().timeZone();
        return database.submit(sql -> {
            var counts = new HashMap<String, Integer>();
            sql.all("SELECT profile, COUNT(*) FROM loot WHERE site = ? GROUP BY profile", row -> counts.put(row.getString(1), row.getInt(2)), site.id());
            var result = new ArrayList<Status>();
            for (var id : site.blueprint().chests().stream().map(chest -> chest.profile()).distinct().sorted().toList()) {
                var profile = profiles.get(id);
                if (profile != null) {
                    var since = sql.one("SELECT since FROM loot_periods WHERE scope = ?", row -> row.getLong(1), scope(profile, site.id())).orElse(null);
                    var next = since == null ? 0 : Periods.end(profile.reset(), since, zone);
                    result.add(new Status(id, profile.reset().enabled() ? profile.reset().mode().name() : "NEVER", since == null ? 0 : since, next, counts.getOrDefault(id, 0)));
                }
            }
            return result;
        });
    }

    /** Tells the server about resets, for profiles where that is turned on. Call it about once a minute. */
    public void announce() {
        for (var profile : content.get().lootProfiles().values()) {
            var reset = profile.reset();
            if (!reset.enabled() || !reset.announce() || reset.mode() != LootProfile.ResetMode.DAILY_WINDOW) {
                continue;
            }
            var start = Periods.start(reset, null, System.currentTimeMillis(), content.get().settings().timeZone());
            var last = announced.put(profile.id(), start);
            if (last != null && last != start) {
                Bukkit.getOnlinePlayers().forEach(player -> content.get().messages().send(player, "loot.reset-announcement", "profile", Text.shortId(profile.id())));
            }
        }
    }

    /** Closes and saves everything. */
    public void close() {
        for (var shown : List.copyOf(open.values())) {
            save(shown);
            List.copyOf(shown.inventory.getViewers()).forEach(viewer -> viewer.closeInventory());
        }
        open.clear();
    }

    /** What a locked chest says, or nothing if it can be opened. */
    public interface Gate {
        Optional<Component> closed(Player player, Site site);
    }
}
