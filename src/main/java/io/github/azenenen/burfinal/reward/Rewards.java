package io.github.azenenen.burfinal.reward;

import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.storage.Database;
import io.github.azenenen.burfinal.util.Chances;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.slf4j.Logger;

/**
 * Hands out rewards. Each one is first written down and then marked as given before the player receives it. So it can be lost if
 * the server crashes in that very moment, but it can never be given twice.
 */
public final class Rewards {

    /** Names are the only text of players that ends up in a command. */
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_.*-]{1,32}");

    /** What one player gets. */
    public record Reward(int experience, List<ItemStack> items, List<String> commands) {
        public boolean isEmpty() {
            return experience == 0 && items.isEmpty() && commands.isEmpty();
        }
    }

    private record History(int clears, long lockedUntil) {}

    private record Waiting(String encounter, int experience, byte[] items, String commands) {}

    private final Supplier<Content> content;
    private final Database database;
    private final AtomicInteger open = new AtomicInteger();
    private final Executor mainThread;
    private final Server server;
    private final Logger logger;
    private final Function<String, Optional<ItemStack>> weapons;
    private final Random random = new Random();

    public Rewards(Supplier<Content> content, Database database, Executor mainThread, Server server, Logger logger, Function<String, Optional<ItemStack>> weapons) {
        this.content = content;
        this.database = database;
        this.mainThread = mainThread;
        this.server = server;
        this.logger = logger;
        this.weapons = weapons;
    }

    /**
     * Rewards everybody who has earned it, once.
     *
     * @param encounter  makes the reward unique
     * @param definition the boss or encounter, for first victories and cooldowns
     * @param shares     the part of the whole contribution of every player who is allowed to get something
     */
    public CompletableFuture<Void> grant(UUID encounter, String definition, RewardTable table, Map<UUID, Double> shares) {
        if (shares.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        var players = List.copyOf(shares.keySet());
        return track(database.submit(sql -> {
            var histories = new HashMap<UUID, History>();
            for (var player : players) {
                histories.put(player, new History(
                        sql.one("SELECT COUNT(*) FROM rewards WHERE player = ? AND definition = ?", row -> row.getInt(1), player.toString(), definition).orElse(0),
                        sql.one("SELECT until FROM lockouts WHERE player = ? AND definition = ?", row -> row.getLong(1), player.toString(), "reward/" + definition)
                                .orElse(0L)));
            }
            return histories;
        }).thenComposeAsync(histories -> {
            var now = System.currentTimeMillis();
            var given = new HashMap<RewardTable.Entry, Integer>();
            var rewards = new HashMap<UUID, Reward>();
            // Rare things that only one player gets go to a random one of those who qualify.
            var order = new ArrayList<>(players);
            java.util.Collections.shuffle(order, random);
            for (var player : order) {
                var history = histories.get(player);
                if (history.lockedUntil() > now) {
                    var online = server.getPlayer(player);
                    if (online != null) {
                        content.get().messages().send(online, "rewards.locked", "time", io.github.azenenen.burfinal.util.Text.duration(history.lockedUntil() - now));
                    }
                    continue;
                }
                rewards.put(player, roll(table, shares.get(player), history.clears() == 0, given, random));
            }
            return store(encounter, definition, table, rewards, now);
        }, mainThread).thenAcceptAsync(stored -> {
            for (var player : stored) {
                var online = server.getPlayer(player);
                if (online != null) {
                    claim(online, true);
                }
            }
        }, mainThread).exceptionally(failure -> {
            logger.error("The rewards of the encounter {} ({}) could not be saved, so nobody got them.", encounter, definition, failure);
            return null;
        }));
    }

    /** Whether something is on its way to a player. */
    public boolean busy() {
        return open.get() > 0;
    }

    private CompletableFuture<Void> track(CompletableFuture<Void> work) {
        open.incrementAndGet();
        return work.whenComplete((nothing, failure) -> open.decrementAndGet());
    }

    /** Chooses what a player gets. */
    Reward roll(RewardTable table, double share, boolean firstClear, Map<RewardTable.Entry, Integer> given, RandomGenerator random) {
        var chosen = new ArrayList<>(table.guaranteed());
        chosen.addAll(firstClear ? table.first() : table.repeat());
        var possible = table.bonus().stream().filter(entry -> share >= entry.share()).toList();
        for (int left = table.rolls().whole(random); left > 0 && !possible.isEmpty(); left--) {
            var entry = Chances.pick(possible, RewardTable.Entry::weight, random);
            if (entry != null) {
                chosen.add(entry);
            }
        }
        int experience = 0;
        var items = new ArrayList<ItemStack>();
        var commands = new ArrayList<String>();
        for (var entry : chosen) {
            if (share < entry.share() || random.nextDouble() >= entry.chance() || entry.perEncounter() > 0 && given.getOrDefault(entry, 0) >= entry.perEncounter()) {
                continue;
            }
            given.merge(entry, 1, Integer::sum);
            switch (entry.type()) {
                case EXPERIENCE -> experience += entry.amount().whole(random);
                case ITEM -> entry.item().create(content.get().items(), random, weapons).ifPresent(items::add);
                case COMMAND -> commands.add(entry.command() + " " + entry.amount().whole(random));
            }
        }
        return new Reward(experience, items, commands);
    }

    private CompletableFuture<List<UUID>> store(UUID encounter, String definition, RewardTable table, Map<UUID, Reward> rewards, long now) {
        record Row(UUID player, int experience, byte[] items, String commands) {}
        var rows = rewards.entrySet().stream().map(entry -> new Row(entry.getKey(), entry.getValue().experience(),
                ItemStack.serializeItemsAsBytes(entry.getValue().items()), String.join("\n", entry.getValue().commands()))).toList();
        return database.submit(sql -> {
            var stored = new ArrayList<UUID>();
            for (var row : rows) {
                // A second call for the same fight changes nothing.
                if (sql.run("INSERT OR IGNORE INTO rewards (encounter, player, definition, created_at, experience, items, commands) VALUES (?, ?, ?, ?, ?, ?, ?)",
                        encounter.toString(), row.player().toString(), definition, now, row.experience(), row.items(), row.commands()) == 1) {
                    stored.add(row.player());
                    if (table.cooldown() > 0) {
                        sql.run("INSERT INTO lockouts (player, definition, until) VALUES (?, ?, ?) ON CONFLICT (player, definition) DO UPDATE SET until = excluded.until",
                                row.player().toString(), "reward/" + definition, now + table.cooldown());
                    }
                }
            }
            return stored;
        });
    }

    /**
     * Gives a player everything that is waiting.
     *
     * @param quiet whether to say nothing if there is nothing
     */
    public CompletableFuture<Void> claim(Player player, boolean quiet) {
        var id = player.getUniqueId().toString();
        return track(database.submit(sql -> sql.all("SELECT encounter, experience, items, commands FROM rewards WHERE player = ? AND claimed_at IS NULL ORDER BY created_at",
                row -> new Waiting(row.getString(1), row.getInt(2), row.getBytes(3), row.getString(4)), id)).thenComposeAsync(waiting -> {
            var messages = content.get().messages();
            if (waiting.isEmpty()) {
                if (!quiet) {
                    messages.send(player, "rewards.nothing");
                }
                return CompletableFuture.<Void>completedFuture(null);
            }
            CompletableFuture<Void> all = CompletableFuture.completedFuture(null);
            for (var reward : waiting) {
                all = all.thenComposeAsync(done -> hand(player, id, reward), mainThread);
            }
            return all;
        }, mainThread).exceptionally(failure -> {
            logger.error("The rewards of {} could not be given.", player.getName(), failure);
            return null;
        }));
    }

    private CompletableFuture<Void> hand(Player player, String id, Waiting reward) {
        if (!player.isOnline()) {
            return CompletableFuture.completedFuture(null);
        }
        var items = ItemStack.deserializeItemsFromBytes(reward.items());
        var free = 0;
        for (var slot : player.getInventory().getStorageContents()) {
            free += slot == null || slot.isEmpty() ? 1 : 0;
        }
        if (free < items.length && !content.get().settings().dropRewards()) {
            content.get().messages().send(player, "rewards.full", "slots", items.length - free);
            return CompletableFuture.completedFuture(null);
        }
        return database.submit(sql -> sql.run("UPDATE rewards SET claimed_at = ? WHERE encounter = ? AND player = ? AND claimed_at IS NULL",
                System.currentTimeMillis(), reward.encounter(), id)).thenComposeAsync(changed -> {
            if (changed == 1 && player.isOnline()) {
                give(player, reward, items);
            } else if (changed == 1) {
                // The player has left in this very moment, so it waits for them again.
                return database.submit(sql -> sql.run("UPDATE rewards SET claimed_at = NULL WHERE encounter = ? AND player = ?", reward.encounter(), id)).thenAccept(back -> {});
            }
            return CompletableFuture.<Void>completedFuture(null);
        }, mainThread);
    }

    private void give(Player player, Waiting reward, ItemStack[] items) {
        if (reward.experience() > 0) {
            player.giveExp(reward.experience(), true);
        }
        for (var left : player.getInventory().addItem(items).values()) {
            player.getWorld().dropItem(player.getLocation(), left, dropped -> {
                dropped.setOwner(player.getUniqueId());
                dropped.setInvulnerable(true);
            });
        }
        for (var line : reward.commands().split("\n")) {
            if (!line.isBlank()) {
                run(player, line);
            }
        }
        content.get().messages().send(player, "rewards.received", "experience", reward.experience(), "items", items.length);
    }

    private void run(Player player, String line) {
        var space = line.lastIndexOf(' ');
        var template = content.get().settings().commands().get(line.substring(0, space));
        if (template == null || !NAME.matcher(player.getName()).matches()) {
            logger.warn("The reward command {} for {} was not run, because it is not in config.yml or the name is not valid.", line, player.getName());
            return;
        }
        server.dispatchCommand(server.getConsoleSender(), template.replace("{player}", player.getName())
                .replace("{uuid}", player.getUniqueId().toString()).replace("{amount}", line.substring(space + 1)));
    }
}
