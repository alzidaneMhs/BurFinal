package io.github.azenenen.burfinal.loot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.azenenen.burfinal.loot.LootProfile.Reset;
import io.github.azenenen.burfinal.loot.LootProfile.ResetMode;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PeriodsTest {

    private static final ZoneId JAKARTA = ZoneId.of("Asia/Jakarta");
    private static final long HOUR = 3_600_000;

    private static Reset reset(ResetMode mode) {
        return new Reset(true, mode, 6 * HOUR, LocalTime.of(4, 0), false);
    }

    private static long at(String time) {
        return Instant.parse(time).toEpochMilli();
    }

    @Test
    void aStructureBeginsItsTimeWithTheFirstVisit() {
        var reset = reset(ResetMode.INSTANCE);
        assertEquals(1000, Periods.start(reset, null, 1000, JAKARTA));
        assertEquals(1000, Periods.start(reset, 1000L, 1000 + 6 * HOUR - 1, JAKARTA));
        assertEquals(1000 + 6 * HOUR, Periods.end(reset, 1000, JAKARTA));
        // Somebody comes back after days: the new time begins now, not somewhere in between.
        assertEquals(1000 + 50 * HOUR, Periods.start(reset, 1000L, 1000 + 50 * HOUR, JAKARTA));
    }

    @Test
    void aSharedTimeGoesOnWithoutVisits() {
        assertEquals(1000 + 48 * HOUR, Periods.start(reset(ResetMode.GLOBAL_PROFILE), 1000L, 1000 + 50 * HOUR, JAKARTA));
    }

    @Test
    void aClockThatWasSetBackDoesNotLockAnything() {
        for (var mode : new ResetMode[] {ResetMode.INSTANCE, ResetMode.GLOBAL_PROFILE}) {
            assertEquals(5000, Periods.start(reset(mode), 900 * HOUR, 5000, JAKARTA));
        }
    }

    @Test
    void withoutAResetTheLootStaysForever() {
        var never = new Reset(false, ResetMode.INSTANCE, HOUR, LocalTime.NOON, false);
        assertEquals(1000, Periods.start(never, 1000L, 1000 + 9_000 * HOUR, JAKARTA));
        assertEquals(Long.MAX_VALUE, Periods.end(never, 1000, JAKARTA));
    }

    @ParameterizedTest
    @CsvSource({
            // Four o'clock in Jakarta is 21:00 UTC of the day before.
            "Asia/Jakarta,     2026-12-30T20:59:59Z, 2026-12-29T21:00:00Z, 2026-12-30T21:00:00Z",
            "Asia/Jakarta,     2026-12-30T21:00:00Z, 2026-12-30T21:00:00Z, 2026-12-31T21:00:00Z",
            "UTC,              2027-01-01T03:00:00Z, 2026-12-31T04:00:00Z, 2027-01-01T04:00:00Z",
            // The night in which the clocks go forward has one hour less.
            "Europe/Berlin,    2026-03-28T12:00:00Z, 2026-03-28T03:00:00Z, 2026-03-29T02:00:00Z",
            // And the one in which they go back has one more.
            "Europe/Berlin,    2026-10-24T12:00:00Z, 2026-10-24T02:00:00Z, 2026-10-25T03:00:00Z"})
    void aDailyTimeFollowsTheClockOfTheServer(String zone, String now, String start, String end) {
        var reset = reset(ResetMode.DAILY_WINDOW);
        assertEquals(at(start), Periods.start(reset, null, at(now), ZoneId.of(zone)));
        assertEquals(at(end), Periods.end(reset, at(start), ZoneId.of(zone)));
    }

    /** At 04:00 on a day on which the clocks jump from 04:00 to 05:00. */
    @Test
    void aTimeThatDoesNotExistMovesForward() {
        var reset = new Reset(true, ResetMode.DAILY_WINDOW, HOUR, LocalTime.of(2, 30), false);
        assertEquals(at("2026-03-29T01:30:00Z"), Periods.start(reset, null, at("2026-03-29T12:00:00Z"), ZoneId.of("Europe/Berlin")));
    }
}
