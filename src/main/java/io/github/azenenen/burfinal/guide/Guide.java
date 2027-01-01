package io.github.azenenen.burfinal.guide;

import io.github.azenenen.burfinal.api.EncounterState;
import io.github.azenenen.burfinal.api.event.EncounterEndEvent;
import io.github.azenenen.burfinal.biome.BiomeDefinition;
import io.github.azenenen.burfinal.boss.BossDefinition;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.discovery.Discoveries;
import io.github.azenenen.burfinal.discovery.Discoveries.Kind;
import io.github.azenenen.burfinal.discovery.Discoveries.Visit;
import io.github.azenenen.burfinal.encounter.EncounterDefinition;
import io.github.azenenen.burfinal.encounter.Encounters;
import io.github.azenenen.burfinal.item.Items;
import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import io.github.azenenen.burfinal.util.Text;
import io.github.azenenen.burfinal.worldgen.WorldgenKeys;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Explains to players what there is to do: with a book, with messages where something is, and with inscriptions that tell the story. */
public final class Guide implements Listener {

    public static final String READ = "burfinal.command.guide";
    public static final String TRACK = "burfinal.command.track";
    public static final String TRAVEL = "burfinal.command.world.enter";

    /** The item that opens the book, in items.yml. */
    public static final String BOOK = "burfinal:guide";

    /** The role of the stones with inscriptions. */
    static final String INSCRIPTION = "relic";

    private final Supplier<Content> content;
    private final Sites sites;
    private final Discoveries discoveries;
    private final Encounters encounters;
    private final Tracker tracker;
    private Quests quests;

    public Guide(Supplier<Content> content, Sites sites, Discoveries discoveries, Encounters encounters, Tracker tracker) {
        this.content = content;
        this.sites = sites;
        this.discoveries = discoveries;
        this.encounters = encounters;
        this.tracker = tracker;
    }

    public Quests quests() {
        if (quests == null || !quests.of(content.get())) {
            quests = new Quests(content.get());
        }
        return quests;
    }

    private Component text(String key, Object... values) {
        return content.get().messages().text("guide." + key, values);
    }

    private void say(Player player, String key, Object... values) {
        content.get().messages().send(player, "guide." + key, values);
    }

    public boolean mayTravel(Player player) {
        return content.get().settings().guide().travel() || player.hasPermission(TRAVEL);
    }

    // --- Messages ---

    /** Call this regularly for every player. */
    public void welcome(Player player) {
        if (!WorldgenKeys.ours(player.getWorld().getKey())) {
            // Somebody who does not know that these worlds exist cannot look for them.
            if (content.get().settings().guide().invite() && mayTravel(player) && player.hasPermission(READ) && !discoveries.has(player.getUniqueId(), Kind.GUIDE, "welcome")
                    && discoveries.visit(player, Kind.GUIDE, "invitation", 0) == Visit.FIRST) {
                say(player, "invitation");
            }
            return;
        }
        if (discoveries.visit(player, Kind.GUIDE, "welcome", 0) != Visit.FIRST) {
            return;
        }
        var book = content.get().settings().guide().book() ? content.get().items().create(BOOK, 1, id -> Optional.empty()) : Optional.<org.bukkit.inventory.ItemStack>empty();
        book.ifPresent(item -> player.getInventory().addItem(item).values().forEach(left -> player.getWorld().dropItem(player.getLocation(), left)));
        say(player, book.isPresent() ? "welcome" : "welcome-without-book");
    }

    /** A player has come to a building. Tells them what it wants, if it wants something. */
    public void arrive(Player player, Site site) {
        var now = content.get();
        var encounter = now.encounterOf(site.blueprint().id());
        var boss = encounter == null ? null : now.bosses().get(encounter.boss());
        if (boss == null || !now.settings().guide().signs() || encounters.at(site).isPresent()) {
            return;
        }
        var wait = encounters.cooldown(site);
        if (wait > 0) {
            say(player, "quiet", "boss", boss.name(), "time", Text.duration(wait));
            return;
        }
        if (!encounter.trigger().touched()) {
            say(player, "begins-itself", "boss", boss.name());
        } else {
            var first = encounter.stages().getFirst();
            var count = first.count() == 0 ? site.blueprint().markers(first.marker()).size() : first.count();
            say(player, count > 1 ? "touch-all" : "touch", "boss", boss.name(), "place", text("places." + Signs.known(first.marker())), "count", count);
        }
        for (var item : Quests.needs(encounter)) {
            say(player, "needs", "amount", item.amount(), "item", now.items().name(item.id()), "has", count(player, item.id()));
            var from = quests().sources(item.id());
            if (!from.isEmpty()) {
                say(player, "from", "item", now.items().name(item.id()), "sources", Component.join(JoinConfiguration.commas(true),
                        from.stream().map(source -> text("source", "boss", source.name(), "place", source.place())).toList()));
            }
        }
    }

    private static int count(Player player, String item) {
        int count = 0;
        for (var stack : player.getInventory().getStorageContents()) {
            if (stack != null && !stack.isEmpty()) {
                var own = Items.idOf(stack);
                count += (own.isPresent() ? own.get().equals(item) : stack.getType().getKey().asString().equals(item)) ? stack.getAmount() : 0;
            }
        }
        return count;
    }

    // --- Inscriptions ---

    private boolean inscription(Player player, Block block) {
        if (block.getType() != Material.LODESTONE) {
            return false;
        }
        for (var site : sites.in(block.getChunk())) {
            var words = content.get().guide().inscriptions().get(site.blueprint().id());
            if (words != null && sites.turn(site, block.getWorld()).isPresent() && site.markers(block.getWorld(), INSCRIPTION).contains(block)) {
                read(player, site.blueprint().id(), words);
                return true;
            }
        }
        return false;
    }

    private void read(Player player, String structure, Component words) {
        say(player, "inscription", "structure", name(structure), "text", words);
        if (discoveries.visit(player, Kind.STORY, structure, 0) == Visit.FIRST) {
            var all = content.get().guide();
            player.giveExp(all.experience(), true);
            say(player, "inscription-new", "count", all.inscriptions().keySet().stream().filter(id -> discoveries.has(player.getUniqueId(), Kind.STORY, id)).count(), "all",
                    all.inscriptions().size());
        }
    }

    private Component name(String structure) {
        var definition = content.get().structures().get(structure);
        return definition == null ? Component.text(Text.shortId(structure)) : definition.name();
    }

    // --- The book ---

    public void open(Player player) {
        player.openBook(book(player));
    }

    /** The book as it is for one player at this moment. */
    Book book(Player player) {
        var chapters = new LinkedHashMap<String, List<Component>>();
        chapters.put("steps", plain(content.get().guide().steps()));
        if (mayTravel(player)) {
            chapters.put("travel", travel());
        }
        chapters.put("quests", quests(player));
        chapters.put("dungeons", dungeons(player));
        chapters.put("tale", plain(content.get().guide().tale()));
        chapters.put("stories", stories(player));

        var cover = new Pages();
        cover.add(content.get().guide().title(), 0);
        cover.add(text("book.intro"), 1);
        var number = 2;
        var first = true;
        for (var chapter : chapters.entrySet()) {
            if (!chapter.getValue().isEmpty()) {
                cover.add(text("book.link", "chapter", text("book.chapters." + chapter.getKey())).clickEvent(ClickEvent.changePage(number)), first ? 1 : 0);
                number += chapter.getValue().size();
                first = false;
            }
        }
        var pages = new ArrayList<>(cover.finish());
        if (pages.size() > 1) {
            // The numbers count on one page. It is only longer if somebody has written very long texts.
            pages.subList(1, pages.size()).clear();
        }
        chapters.values().forEach(pages::addAll);
        return Book.book(content.get().guide().title(), Component.text("BurFinal"), pages);
    }

    private static List<Component> plain(List<Component> paragraphs) {
        var pages = new Pages();
        paragraphs.forEach(paragraph -> pages.add(paragraph, 1));
        return pages.finish();
    }

    private List<Component> travel() {
        var pages = new Pages();
        pages.add(text("book.travel"), 0);
        for (var dimension : WorldgenKeys.DIMENSIONS) {
            pages.add(text("book.link", "chapter", text("worlds." + dimension)).clickEvent(ClickEvent.runCommand("/burfinal world enter " + dimension)), dimension.equals("overworld") ? 1 : 0);
        }
        pages.add(text("book.link", "chapter", text("book.back")).clickEvent(ClickEvent.runCommand("/burfinal world leave")), 1);
        return pages.finish();
    }

    /** The encounters a player has helped to win, as the bosses they were against. */
    private boolean defeated(UUID player, String boss) {
        return discoveries.names(player, Kind.FIGHT).stream().anyMatch(id -> {
            var encounter = content.get().encounters().get(id);
            return boss.equals(encounter == null ? id : encounter.boss());
        });
    }

    private List<Component> quests(Player player) {
        var now = content.get();
        var pages = new Pages();
        pages.add(text("book.quests"), 0);
        var shown = new java.util.HashSet<String>();
        for (var name : WorldgenKeys.SIGNATURE) {
            var biome = now.biomes().get(Node.full(name));
            if (biome == null) {
                continue;
            }
            pages.next();
            pages.add(text(discoveries.has(player.getUniqueId(), Kind.BIOME, biome.id()) ? "book.land-found" : "book.land", "land", biome.name()), 0);
            for (var rule : biome.roaming()) {
                pages.add(boss(player, now.bosses().get(rule.boss()), text("book.roams"), null), 1);
            }
            for (var structure : biome.structures()) {
                var encounter = now.encounterOf(structure);
                // Some buildings stand in several lands. They are listed where most of the story takes place.
                if (encounter != null && home(structure).equals(biome.id()) && shown.add(structure)) {
                    pages.add(boss(player, now.bosses().get(encounter.boss()), Component.text(now.structures().get(structure).plainName()), encounter), 1);
                }
            }
        }
        for (var dimension : WorldgenKeys.DIMENSIONS) {
            pages.next();
            pages.add(text("book.elsewhere", "world", text("worlds." + dimension)), 0);
            sites.blueprints().values().stream().filter(blueprint -> blueprint.dimension().equals(dimension) && now.encounterOf(blueprint.id()) != null
                    && now.structures().containsKey(blueprint.id())).sorted(java.util.Comparator.comparing(blueprint -> blueprint.tier())).forEach(blueprint -> {
                        if (shown.add(blueprint.id())) {
                            var encounter = now.encounterOf(blueprint.id());
                            pages.add(boss(player, now.bosses().get(encounter.boss()), Component.text(now.structures().get(blueprint.id()).plainName()), encounter), 1);
                        }
                    });
        }
        return pages.finish();
    }

    /** The first signature biome with a building, or nothing. */
    private String home(String structure) {
        return WorldgenKeys.SIGNATURE.stream().map(name -> content.get().biomes().get(Node.full(name))).filter(Objects::nonNull)
                .filter(biome -> biome.structures().contains(structure)).map(BiomeDefinition::id).findFirst().orElse("");
    }

    private Component boss(Player player, BossDefinition boss, Component place, EncounterDefinition encounter) {
        var entry = text(defeated(player.getUniqueId(), boss.id()) ? "book.boss-defeated" : "book.boss", "boss", boss.plainName()).appendNewline().append(text("book.place", "place", place));
        var hover = boss.name().append(Component.newline()).append(text("book.about", "title", boss.title()));
        if (encounter != null) {
            for (var item : Quests.needs(encounter)) {
                var name = content.get().items().name(item.id());
                entry = entry.appendNewline().append(text("book.needs", "amount", item.amount(), "item", name.color(null)));
                for (var source : quests().sources(item.id())) {
                    hover = hover.appendNewline().append(text("book.source", "item", name, "source", text("source", "boss", source.name(), "place", source.place())));
                }
            }
        }
        return lead(player, entry, hover, encounter == null ? null : encounter.structure());
    }

    /** Makes a text show the way when it is clicked. */
    private Component lead(Player player, Component entry, Component hover, String structure) {
        if (structure == null || !content.get().settings().guide().tracker() || !player.hasPermission(TRACK)) {
            return entry.hoverEvent(HoverEvent.showText(hover));
        }
        return entry.hoverEvent(HoverEvent.showText(hover.appendNewline().append(text("book.click")))).clickEvent(ClickEvent.runCommand("/burfinal track " + Text.shortId(structure)));
    }

    private List<Component> dungeons(Player player) {
        var now = content.get();
        var pages = new Pages();
        pages.add(text("book.dungeons"), 0);
        now.dungeons().values().stream().sorted(java.util.Comparator.comparing(dungeon -> sites.blueprints().get(dungeon.structure()).tier())).forEach(dungeon -> {
            var blueprint = sites.blueprints().get(dungeon.structure());
            var boss = now.bosses().get(now.encounters().get(dungeon.encounter()).boss());
            var lands = now.biomes().values().stream().filter(biome -> biome.structures().contains(dungeon.structure())).map(biome -> (Component) Component.text(biome.name())).toList();
            var entry = text(defeated(player.getUniqueId(), boss.id()) ? "book.boss-defeated" : "book.boss", "boss", dungeon.plainName()).appendNewline()
                    .append(text("book.place", "place", lands.isEmpty() ? text("worlds." + blueprint.dimension()) : lands.getFirst()));
            var hover = boss.name().appendNewline().append(text("book.about", "title", boss.title()));
            pages.add(lead(player, entry, hover, dungeon.structure()), 1);
        });
        return pages.finish();
    }

    private List<Component> stories(Player player) {
        var now = content.get();
        var id = player.getUniqueId();
        var pages = new Pages();
        pages.add(text("book.stories", "count", now.guide().inscriptions().keySet().stream().filter(name -> discoveries.has(id, Kind.STORY, name)).count(), "all",
                now.guide().inscriptions().size()), 0);
        var unread = new ArrayList<Component>();
        for (var story : now.guide().stories().entrySet()) {
            var biome = now.biomes().get(story.getKey());
            if (biome == null) {
                continue;
            }
            if (discoveries.has(id, Kind.BIOME, biome.id())) {
                pages.next();
                pages.add(text("book.land-found", "land", biome.name()), 0);
                story.getValue().forEach(paragraph -> pages.add(paragraph, 1));
            } else {
                unread.add(text("book.land", "land", biome.name()));
            }
        }
        if (!unread.isEmpty()) {
            pages.next();
            pages.add(text("book.unread"), 0);
            unread.forEach(land -> pages.add(land, 1));
        }
        pages.next();
        for (var stone : now.guide().inscriptions().entrySet()) {
            if (discoveries.has(id, Kind.STORY, stone.getKey()) && now.structures().containsKey(stone.getKey())) {
                pages.add(text("book.stone", "structure", now.structures().get(stone.getKey()).plainName()).appendNewline().append(stone.getValue()), 1);
            }
        }
        return pages.finish();
    }

    // --- Players ---

    /** Shows the way to where an item is needed. */
    private boolean lead(Player player, String item) {
        var uses = quests().uses(item);
        if (uses.isEmpty() || !player.hasPermission(TRACK)) {
            return false;
        }
        if (uses.size() == 1) {
            tracker.start(player, uses.iterator().next());
        } else {
            say(player, "track.choose", "places", Component.join(JoinConfiguration.commas(true), uses.stream()
                    .map(structure -> name(structure).clickEvent(ClickEvent.runCommand("/burfinal track " + Text.shortId(structure)))).toList()));
        }
        return true;
    }

    /** Whether a right-click does something with a block, such as opening a door. Minecraft has no exact list, but this one is good enough for a book. */
    @SuppressWarnings("deprecation")
    private static boolean useful(Block block) {
        return block.getType().isInteractable();
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        var player = event.getPlayer();
        var onBlock = event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null;
        if (event.getHand() != EquipmentSlot.HAND || !onBlock && event.getAction() != Action.RIGHT_CLICK_AIR) {
            return;
        }
        if (onBlock && event.useInteractedBlock() != org.bukkit.event.Event.Result.DENY && !(player.isSneaking() && !player.getInventory().getItemInMainHand().isEmpty())
                && inscription(player, event.getClickedBlock())) {
            event.setCancelled(true);
            return;
        }
        var item = Items.idOf(event.getItem()).orElse(null);
        if (BOOK.equals(item) && (!onBlock || !useful(event.getClickedBlock())) && player.hasPermission(READ)) {
            open(player);
        } else if (item != null && !onBlock && content.get().settings().guide().tracker()) {
            lead(player, item);
        }
    }

    @EventHandler
    public void onEnd(EncounterEndEvent event) {
        if (event.encounter().state() == EncounterState.COMPLETED) {
            event.encounter().participants().keySet().forEach(player -> discoveries.won(player, event.encounter().definition()));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        tracker.forget(event.getPlayer().getUniqueId());
    }
}
