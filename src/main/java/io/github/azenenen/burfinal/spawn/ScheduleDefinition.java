package io.github.azenenen.burfinal.spawn;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Span;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import org.bukkit.NamespacedKey;

/**
 * A file in {@code spawns/}: a boss that appears by itself, at certain times or where players are.
 *
 * @param encounter the ID of an encounter or of a boss
 * @param times     times of the day. If there are none, {@code every} counts
 * @param days      the days on which the times are valid. Empty for all
 * @param warnings  milliseconds before the start at which the server is told
 * @param retries   how often it is tried again if it was not possible
 */
public record ScheduleDefinition(String id, boolean enabled, String encounter, Mode mode, List<LocalTime> times, Set<DayOfWeek> days, long every, int leastOnline,
                                 List<Long> warnings, int retries, long retryAfter, Place place, String name) {

    public enum Mode {
        /** At certain times, whoever is there. */
        WORLD_EVENT,
        /** While somebody is in an area. */
        WORLD_REGION
    }

    /**
     * Where it appears. An encounter with an arena at a fixed place does not need one.
     *
     * @param point    exactly there, or {@code null}
     * @param from     the corner of the area for {@code WORLD_REGION}, or {@code null}
     * @param distance to a random player in that world, if there is no point
     * @param presence ticks that somebody has to be in the area first
     */
    public record Place(NamespacedKey world, double[] point, double[] from, double[] to, Span distance, int presence) {
        public boolean contains(double x, double y, double z) {
            return from != null && x >= from[0] && x <= to[0] && y >= from[1] && y <= to[1] && z >= from[2] && z <= to[2];
        }
    }

    public static ScheduleDefinition read(Node node) {
        var mode = node.option("trigger", Mode.class, Mode.WORLD_EVENT);
        var times = new TreeSet<>(node.each("times", ScheduleDefinition::time, "a time such as 20:00"));
        var days = node.each("days", name -> {
            try {
                return DayOfWeek.valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                return null;
            }
        }, "a day such as saturday");
        var every = node.millis("every", 0);
        if (times.isEmpty() && every < 60_000) {
            node.problem("every", "must be at least 1m, or give times");
        }
        var warnings = new TreeSet<Long>(java.util.Comparator.reverseOrder());
        for (var minutes : node.each("warn-minutes-before", ScheduleDefinition::minutes, "a number of minutes")) {
            warnings.add(minutes * 60_000L);
        }
        var definition = new ScheduleDefinition(node.requiredId("id"), node.flag("enabled", true), node.requiredId("encounter"), mode, List.copyOf(times), Set.copyOf(days), every,
                node.whole("least-players-online", 1, 0, 1_000), List.copyOf(warnings), node.whole("retries", 3, 0, 20), Math.max(5_000, node.millis("retry-after", 60_000)),
                place(node, mode), node.requiredText("name"));
        node.reportUnknown();
        return definition;
    }

    private static Place place(Node node, Mode mode) {
        var child = node.child("place");
        var world = child.find("world", null, NamespacedKey::fromString, "the key of a world, such as burfinal:overworld");
        var point = child.has("point") ? child.vector("point", 0, 0, 0) : null;
        double[] from = null;
        double[] to = null;
        if (child.has("from") || child.has("to") || mode == Mode.WORLD_REGION) {
            if (!child.has("from") || !child.has("to")) {
                child.problem("from", "and \"to\" are needed for an area");
            }
            var one = child.vector("from", 0, 0, 0);
            var other = child.vector("to", 0, 0, 0);
            from = new double[] {Math.min(one[0], other[0]), Math.min(one[1], other[1]), Math.min(one[2], other[2])};
            to = new double[] {Math.max(one[0], other[0]), Math.max(one[1], other[1]), Math.max(one[2], other[2])};
        }
        var place = new Place(world, point, from, to, child.span("distance-to-player", new Span(24, 40), 96), child.ticks("presence", 600));
        child.reportUnknown();
        if (world == null && (point != null || from != null)) {
            node.problem("place.world", "is missing");
        }
        return place;
    }

    private static LocalTime time(String text) {
        try {
            return LocalTime.parse(text);
        } catch (DateTimeException exception) {
            return null;
        }
    }

    private static Integer minutes(String text) {
        return text.matches("\\d{1,4}") ? Integer.valueOf(text) : null;
    }

    /**
     * When it is due next.
     *
     * @param last when it has happened the last time, or 0
     */
    public long next(long last, long now, ZoneId zone) {
        if (times.isEmpty()) {
            return last == 0 ? now + every : Math.max(now, last + every);
        }
        var today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
        for (int day = 0; day <= 7; day++) {
            var date = today.plusDays(day);
            if (!days.isEmpty() && !days.contains(date.getDayOfWeek())) {
                continue;
            }
            for (var time : times) {
                // A time that does not exist because of daylight saving is moved behind the gap.
                var at = date.atTime(time).atZone(zone).toInstant().toEpochMilli();
                if (at > now) {
                    return at;
                }
            }
        }
        return Long.MAX_VALUE;
    }
}
