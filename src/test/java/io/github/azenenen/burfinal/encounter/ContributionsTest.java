package io.github.azenenen.burfinal.encounter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.encounter.Contributions.Weights;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ContributionsTest {

    private final UUID ayu = new UUID(0, 1);
    private final UUID budi = new UUID(0, 2);
    private final UUID citra = new UUID(0, 3);
    private final Contributions all = new Contributions(Weights.DEFAULT);

    private void time(UUID player, int seconds) {
        for (int i = 0; i < seconds; i++) {
            all.second(player);
        }
    }

    private double share(UUID player) {
        return all.parts().get(player).share();
    }

    @Test
    void sharesAddUpToOne() {
        all.damage(ayu, 750);
        all.damage(budi, 250);
        all.tanked(budi, 40);
        all.objective(citra, 2);
        time(ayu, 60);
        time(budi, 60);
        time(citra, 30);
        assertEquals(1, share(ayu) + share(budi) + share(citra), 1e-9);
        assertTrue(share(ayu) > share(budi));
        assertTrue(all.parts().get(citra).eligible(), "seals count as well");
    }

    @Test
    void aSingleKindIsTheWhole() {
        all.damage(ayu, 10);
        assertEquals(1, share(ayu), 1e-9);
    }

    @Test
    void whoOnlyStandsThereGetsNothing() {
        all.damage(ayu, 500);
        time(ayu, 100);
        time(budi, 1000);
        assertTrue(share(budi) > 0);
        assertFalse(all.parts().get(budi).eligible());
    }

    @Test
    void oneHitAtTheEndIsNotEnough() {
        all.damage(ayu, 990);
        time(ayu, 100);
        all.damage(budi, 10);
        time(budi, 5);
        assertFalse(all.parts().get(budi).eligible());
    }

    @Test
    void beingHitOnPurposeHasALimit() {
        all.tanked(ayu, 100_000);
        all.tanked(budi, 80);
        time(ayu, 60);
        time(budi, 60);
        assertEquals(share(budi), share(ayu), 1e-9);
    }

    @Test
    void impossibleNumbersDoNotCount() {
        all.damage(ayu, 100);
        for (var wrong : new double[] {Double.NaN, Double.POSITIVE_INFINITY, -50, 0}) {
            all.damage(budi, wrong);
            all.tanked(budi, wrong);
            all.objective(budi, wrong);
        }
        assertFalse(all.parts().containsKey(budi));
        assertEquals(1, share(ayu), 1e-9);
    }

    @Test
    void nobodyDidAnything() {
        assertTrue(all.parts().isEmpty());
        all.restore(ayu, 0, 0, 0, 0);
        assertEquals(0, share(ayu));
        assertFalse(all.parts().get(ayu).eligible());
    }
}
