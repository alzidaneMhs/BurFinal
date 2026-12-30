package io.github.azenenen.burfinal.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.worldgen.WorldgenReport.Facts;
import io.github.azenenen.burfinal.worldgen.WorldgenReport.Result;
import java.util.List;
import org.junit.jupiter.api.Test;

class WorldgenReportTest {

    private static List<Result> results(Facts facts) {
        return WorldgenReport.of(facts).lines().stream().map(WorldgenReport.Line::result).toList();
    }

    @Test
    void everythingWorks() {
        var facts = new Facts("Paper", "1.21.11", "100", true, "BurFinal/worldgen", null, true, true, true, "world_burfinal_poc");
        assertEquals(List.of(Result.OK, Result.OK, Result.OK, Result.OK, Result.OK, Result.OK), results(facts));
        assertTrue(WorldgenReport.of(facts).healthy());
    }

    @Test
    void anotherServerIsOnlyAWarning() {
        var facts = new Facts("Purpur", "1.21.11", "100", false, "BurFinal/worldgen", null, true, true, true, "world_burfinal_poc");
        assertEquals(Result.WARNING, results(facts).getFirst());
        assertTrue(WorldgenReport.of(facts).healthy());
    }

    @Test
    void missingPackIsReportedOnce() {
        var facts = new Facts("Paper", "1.21.11", "100", true, null, "it is damaged", false, false, false, null);
        assertEquals(List.of(Result.OK, Result.PROBLEM), results(facts));
        assertTrue(WorldgenReport.of(facts).lines().get(1).text().endsWith("because it is damaged"));
    }

    @Test
    void disabledPackAndWhatIsMissingBecauseOfIt() {
        var facts = new Facts("Paper", "1.21.11", "100", true, "BurFinal/worldgen", null, false, false, false, null);
        assertEquals(List.of(Result.OK, Result.OK, Result.PROBLEM, Result.PROBLEM, Result.PROBLEM, Result.PROBLEM), results(facts));
        assertFalse(WorldgenReport.of(facts).healthy());
    }

    @Test
    void otherVersionIsAProblem() {
        var facts = new Facts("Paper", "26.4.1", "100", true, null, "it is made for Minecraft 1.21.11", false, false, false, null);
        assertEquals(List.of(Result.PROBLEM, Result.PROBLEM), results(facts));
    }
}
