package io.github.azenenen.burfinal.loot;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;

/** Calculates since when the current loot counts, and when there is new. All times are UTC milliseconds. */
final class Periods {

    private Periods() {}

    /**
     * @param since the start of the last known period, or {@code null} if there was none
     * @return the start of the current one
     */
    static long start(LootProfile.Reset reset, Long since, long now, ZoneId zone) {
        if (!reset.enabled()) {
            return since == null ? now : since;
        }
        return switch (reset.mode()) {
            // The time begins when somebody opens the first chest, so nobody comes to a structure that was just emptied by time.
            case INSTANCE -> since == null || now >= since + reset.interval() || since > now ? now : since;
            case GLOBAL_PROFILE -> since == null || since > now ? now : since + (now - since) / reset.interval() * reset.interval();
            case DAILY_WINDOW -> daily(reset.time(), now, zone, 0);
        };
    }

    /** When the period that began at {@code start} ends, or {@link Long#MAX_VALUE}. */
    static long end(LootProfile.Reset reset, long start, ZoneId zone) {
        if (!reset.enabled()) {
            return Long.MAX_VALUE;
        }
        return reset.mode() == LootProfile.ResetMode.DAILY_WINDOW ? daily(reset.time(), start, zone, 1) : start + reset.interval();
    }

    /**
     * The last time the clock showed this time, or a later day of it. When clocks are changed, a time that does not exist on that
     * day moves forward by an hour, and of a time that exists twice the first counts.
     */
    private static long daily(LocalTime time, long now, ZoneId zone, int later) {
        var date = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
        if (date.atTime(time).atZone(zone).toInstant().toEpochMilli() > now) {
            date = date.minusDays(1);
        }
        return date.plusDays(later).atTime(time).atZone(zone).toInstant().toEpochMilli();
    }
}
