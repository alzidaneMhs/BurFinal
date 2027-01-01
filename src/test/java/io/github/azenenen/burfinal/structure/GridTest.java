package io.github.azenenen.burfinal.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.worldgen.EmbeddedPack;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** Compares what the plugin calculates with what the real engine of Minecraft 1.21.11 has begun in the same chunks. Two seeds were recorded, one of them negative. */
class GridTest {

    private record Real(String set, long seed, Grid.Start start, String biome, String structure) {}

    private static List<Real> recorded() throws IOException {
        try (var in = GridTest.class.getResourceAsStream("/real-structures.txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().map(line -> line.split(" "))
                    .map(part -> new Real(part[0], Long.parseLong(part[1]), new Grid.Start(Integer.parseInt(part[2]), Integer.parseInt(part[3])), part[4], part[5].equals("-") ? null : part[5])).toList();
        }
    }

    private final Grid grid;

    GridTest() throws IOException {
        grid = new Grid(new EmbeddedPack()::read);
    }

    @Test
    void thePlacesAreThoseOfMinecraft() throws IOException {
        for (var real : recorded()) {
            var rule = grid.rule(real.set()).orElseThrow();
            assertEquals(real.start(), rule.start(real.seed(), Math.floorDiv(real.start().x(), rule.spacing()), Math.floorDiv(real.start().z(), rule.spacing())));
            if (real.structure() != null) {
                assertTrue(grid.begins(rule, real.seed(), real.start()), "nothing should begin where there is " + real);
            }
        }
    }

    @Test
    void theDrawIsThatOfMinecraft() throws IOException {
        var right = new TreeMap<String, Integer>();
        var all = new TreeMap<String, Integer>();
        var wrong = new ArrayList<String>();
        for (var real : recorded()) {
            var rule = grid.rule(real.set()).orElseThrow();
            var fits = grid.begins(rule, real.seed(), real.start()) ? Grid.drawn(rule, real.seed(), real.start(), real.biome()) : List.<String>of();
            if (real.structure() == null) {
                if (!fits.isEmpty()) {
                    wrong.add(real + " should be " + fits.getFirst());
                }
                continue;
            }
            all.merge(real.set(), 1, Integer::sum);
            if (!fits.isEmpty() && fits.getFirst().equals(real.structure())) {
                right.merge(real.set(), 1, Integer::sum);
            } else {
                wrong.add(real + " should be " + fits);
            }
        }
        System.out.println(right + " of " + all);
        wrong.forEach(System.out::println);
        all.forEach((set, count) -> assertTrue(right.getOrDefault(set, 0) >= count * 0.9, set + ": only " + right.get(set) + " of " + count + " are right"));
    }
}
