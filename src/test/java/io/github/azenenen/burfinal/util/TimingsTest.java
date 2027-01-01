package io.github.azenenen.burfinal.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Logs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class TimingsTest {

    private final Timings timings = new Timings(LoggerFactory.getLogger("BurFinal"));

    @BeforeEach
    void forget() {
        Logs.LINES.clear();
    }

    private static void work(int milliseconds) {
        var end = System.nanoTime() + milliseconds * 1_000_000L;
        while (System.nanoTime() < end) {
            Thread.onSpinWait();
        }
    }

    @Test
    void theSlowestPartIsFirst() {
        for (int i = 0; i < 4; i++) {
            int tick = i;
            // Far more than a busy computer can add to the other part.
            timings.measure("fights", () -> work(tick == 2 ? 60 : 0));
            timings.measure("guide", () -> work(1));
            timings.next();
        }
        var first = timings.parts().getFirst();
        assertEquals("fights", first.part());
        assertTrue(first.most() >= 60 && first.average() >= 15 && first.average() < first.most(), first.toString());
        assertTrue(timings.total().most() >= 61, timings.total().toString());
    }

    @Test
    void onlyTheLastMinuteCounts() {
        timings.measure("fights", () -> work(10));
        timings.next();
        for (int i = 0; i < 1_200; i++) {
            timings.measure("fights", () -> {});
            timings.next();
        }
        assertTrue(timings.total().most() < 10, timings.total().toString());
    }

    @Test
    void aSlowTickIsToldOnlyOnceInAMinute() {
        for (int i = 0; i < 3; i++) {
            timings.measure("building", () -> work(30));
            timings.next();
        }
        assertEquals(1, Logs.LINES.stream().filter(line -> line.toString().contains("of which") && line.toString().contains("for building")).count(), Logs.LINES.toString());
    }

    @Test
    void aFailureIsMeasuredToo() {
        try {
            timings.measure("fights", () -> {
                work(5);
                throw new IllegalStateException();
            });
        } catch (IllegalStateException expected) {
            timings.next();
        }
        assertTrue(timings.total().most() >= 5);
    }
}
