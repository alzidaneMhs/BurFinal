package io.github.azenenen.burfinal.loot;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Span;
import io.github.azenenen.burfinal.structure.Tier;
import java.time.DateTimeException;
import java.time.LocalTime;
import java.util.List;

/**
 * How the chests of some structures are filled, for whom, and when again.
 *
 * @param books which chance and which table count for a book of BurEnchant, or {@code null} for none
 */
public record LootProfile(String id, Mode mode, List<Rolls> tables, Tier books, Span experience, Reset reset) {

    public enum Mode { PER_PLAYER, PER_PARTY, SHARED }

    public enum ResetMode { INSTANCE, GLOBAL_PROFILE, DAILY_WINDOW }

    public record Rolls(String table, Span rolls) {}

    /**
     * @param interval milliseconds
     * @param time     the time of the day for {@code DAILY_WINDOW}
     * @param announce tells the whole server about it. Not possible for {@code INSTANCE}
     */
    public record Reset(boolean enabled, ResetMode mode, long interval, LocalTime time, boolean announce) {}

    public static LootProfile read(String id, Node node) {
        var tables = node.children("tables").stream().map(table -> {
            var rolls = new Rolls(table.requiredId("table"), table.span("rolls", Span.ONE, 27));
            table.reportUnknown();
            return rolls;
        }).toList();
        if (tables.isEmpty()) {
            node.problem("tables", "is missing");
        }
        var reset = node.child("reset");
        var profile = new LootProfile(id, node.option("mode", Mode.class, Mode.PER_PLAYER), tables,
                node.has("enchantment-books") ? node.option("enchantment-books", Tier.class, null) : null, node.span("experience", new Span(0, 0), 100_000),
                new Reset(reset.flag("enabled", true), reset.option("mode", ResetMode.class, ResetMode.INSTANCE),
                        Math.max(60_000, reset.millis("interval", 6 * 3_600_000L)), reset.find("time", LocalTime.of(4, 0), LootProfile::time, "a time such as 04:00"),
                        reset.flag("announce", false)));
        reset.reportUnknown();
        node.reportUnknown();
        return profile;
    }

    /** The table with the books, or {@code null}. */
    public String bookTable() {
        return books == null ? null : Node.full("books_" + books.name().toLowerCase(java.util.Locale.ROOT));
    }

    private static LocalTime time(String text) {
        try {
            return LocalTime.parse(text);
        } catch (DateTimeException exception) {
            return null;
        }
    }
}
