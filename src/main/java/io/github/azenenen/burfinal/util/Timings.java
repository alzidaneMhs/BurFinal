package io.github.azenenen.burfinal.util;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;

/** Measures how long the parts of the plugin work in every tick, so that the owner of a slow server can see whether BurFinal is the reason. */
public final class Timings {

    /** One minute. */
    private static final int TICKS = 1_200;

    /** A tick has 50 milliseconds. If the plugin alone needs this many, players notice it. */
    private static final double SLOW = 25;

    /** In milliseconds. */
    public record Time(String part, double average, double most) {}

    private final Logger logger;
    private final Map<String, long[]> parts = new LinkedHashMap<>();
    private int tick;
    private int ticks;
    private long told = -TICKS;
    private long all;

    public Timings(Logger logger) {
        this.logger = logger;
    }

    public void measure(String part, Runnable work) {
        long began = System.nanoTime();
        try {
            work.run();
        } finally {
            parts.computeIfAbsent(part, name -> new long[TICKS])[tick] += System.nanoTime() - began;
        }
    }

    /** Call this once after everything else in a tick. */
    public void next() {
        double now = parts.values().stream().mapToLong(times -> times[tick]).sum() / 1e6;
        all++;
        if (now >= SLOW && all - told >= TICKS) {
            told = all;
            var worst = parts.entrySet().stream().max(Comparator.comparingLong(entry -> entry.getValue()[tick])).orElseThrow();
            logger.info(String.format(Locale.ROOT, "BurFinal needed %.0f ms in one tick, of which %.0f ms for %s.", now, worst.getValue()[tick] / 1e6, worst.getKey()));
        }
        tick = (tick + 1) % TICKS;
        ticks = Math.min(TICKS, ticks + 1);
        parts.values().forEach(times -> times[tick] = 0);
    }

    /** All parts together. */
    public Time total() {
        var sums = new long[TICKS];
        parts.values().forEach(times -> Arrays.setAll(sums, i -> sums[i] + times[i]));
        return time("all", sums);
    }

    /** The parts in the last minute, beginning with the one that needs most. */
    public List<Time> parts() {
        return parts.entrySet().stream().map(entry -> time(entry.getKey(), entry.getValue())).sorted(Comparator.comparingDouble(Time::average).reversed()).toList();
    }

    private Time time(String part, long[] times) {
        return new Time(part, Arrays.stream(times).sum() / 1e6 / Math.max(1, ticks), Arrays.stream(times).max().orElse(0) / 1e6);
    }
}
