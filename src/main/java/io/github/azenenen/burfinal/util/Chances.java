package io.github.azenenen.burfinal.util;

import java.util.List;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;

/** Things that are chosen at random, some of them more often than others. */
public final class Chances {

    private Chances() {}

    /** @return {@code null} if nothing can be chosen */
    public static <T> T pick(List<T> all, ToIntFunction<T> weight, RandomGenerator random) {
        long total = 0;
        for (var one : all) {
            total += Math.max(0, weight.applyAsInt(one));
        }
        if (total == 0) {
            return null;
        }
        var left = random.nextLong(total);
        for (var one : all) {
            left -= Math.max(0, weight.applyAsInt(one));
            if (left < 0) {
                return one;
            }
        }
        throw new IllegalStateException();
    }
}
