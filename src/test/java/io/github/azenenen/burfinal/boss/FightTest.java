package io.github.azenenen.burfinal.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import java.util.List;
import org.junit.jupiter.api.Test;

class FightTest {

    @Test
    void aBossAppearsAndIsGoneAfterTheFightWasCancelled() throws Exception {
        try (var game = new Game()) {
            game.player("Ayu", 5, 0);
            var fight = game.api().spawnBoss("burfinal:null_herald", game.ground(0, 0));
            game.run(100);
            assertEquals(List.of(), game.complaints());
            assertEquals(1, game.api().activeBosses().size());
            assertTrue(game.api().cancelEncounter(fight.id()));
            game.run(5);
            assertEquals(0, game.api().activeBosses().size());
            assertEquals(1, game.world.getLivingEntities().size(), "only the player is left");
        }
    }
}
