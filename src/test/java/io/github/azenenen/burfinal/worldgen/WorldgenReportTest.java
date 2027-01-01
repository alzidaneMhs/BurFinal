package io.github.azenenen.burfinal.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.worldgen.WorldgenReport.Facts;
import io.github.azenenen.burfinal.worldgen.WorldgenReport.Result;
import java.util.LinkedHashMap;
import java.util.List;
import org.junit.jupiter.api.Test;

class WorldgenReportTest {

    private static List<Result> results(Facts facts) {
        return WorldgenReport.of(facts).lines().stream().map(WorldgenReport.Line::result).toList();
    }

    private static Facts facts(String brand, String version, String name, String problem, boolean enabled, List<String> missing, String folder) {
        var worlds = new LinkedHashMap<String, String>();
        worlds.put("burfinal:overworld", folder);
        return new Facts(brand, version, "133", brand.equals("Paper"), name, problem, enabled, "EXTREME", 2, 65, missing, 152, List.of(), worlds);
    }

    @Test
    void everythingWorks() {
        var facts = facts("Paper", "1.21.11", "BurFinal/worldgen", null, true, List.of(), "world/dimensions/burfinal/overworld");
        assertEquals(List.of(Result.OK, Result.OK, Result.OK, Result.OK, Result.OK, Result.OK, Result.OK), results(facts));
        assertTrue(WorldgenReport.of(facts).healthy());
        assertTrue(WorldgenReport.of(facts).lines().get(3).text().contains("your settings replace 2 files"));
    }

    @Test
    void anotherServerIsOnlyAWarning() {
        var facts = facts("Purpur", "1.21.11", "BurFinal/worldgen", null, true, List.of(), "folder");
        assertEquals(Result.WARNING, results(facts).getFirst());
        assertTrue(WorldgenReport.of(facts).healthy());
    }

    @Test
    void missingPackIsReportedOnce() {
        var facts = facts("Paper", "1.21.11", null, "it is damaged", false, List.of("a"), null);
        assertEquals(List.of(Result.OK, Result.PROBLEM), results(facts));
        assertTrue(WorldgenReport.of(facts).lines().get(1).text().endsWith("because it is damaged"));
    }

    @Test
    void disabledPackAndWhatIsMissingBecauseOfIt() {
        var facts = facts("Paper", "1.21.11", "BurFinal/worldgen", null, false, List.of("a", "b", "c", "d", "e", "f", "g"), null);
        assertEquals(List.of(Result.OK, Result.OK, Result.PROBLEM, Result.OK, Result.PROBLEM, Result.OK, Result.PROBLEM), results(facts));
        assertTrue(WorldgenReport.of(facts).lines().get(4).text().contains("a, b, c, d, e and 2 more"));
        assertFalse(WorldgenReport.of(facts).healthy());
    }

    @Test
    void otherVersionIsAProblem() {
        assertEquals(List.of(Result.PROBLEM, Result.PROBLEM), results(facts("Paper", "26.4.1", null, "it is made for Minecraft 1.21.11", false, List.of(), null)));
    }
}
