package io.github.azenenen.burfinal.config;

import java.util.random.RandomGenerator;

/** A number between two others, both included. */
public record Span(double least, double most) {

    public static final Span ONE = new Span(1, 1);

    public int whole(RandomGenerator random) {
        return (int) least + (most > least ? random.nextInt((int) most - (int) least + 1) : 0);
    }
}
