package io.github.azenenen.burfinal.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import io.github.azenenen.burfinal.sim.Arena;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.world.ChunkLoadEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Blocks that are only changed for a while must always come back. */
class TemporaryBlocksTest {

    private final Game game = new Game();
    private final Arena world = game.world;
    private final TemporaryBlocks blocks = game.part("blocks");

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    private Block change(int chunk, int ticks) {
        var block = world.getBlockAt(chunk * 16 + 3, Arena.FLOOR - 1, ticks % 16);
        block.setType(Material.STONE);
        assertEquals(1, blocks.change("fight", List.of(block), Bukkit.createBlockData("minecraft:magma_block"), ticks));
        assertEquals(Material.MAGMA_BLOCK, block.getType());
        return block;
    }

    private void load(int chunk) {
        new ChunkLoadEvent(world.getChunkAt(chunk, 0), false).callEvent();
    }

    @Test
    void theyComeBackWhenTheirTimeIsOver() {
        var block = change(0, 20);
        game.run(10);
        assertEquals(Material.MAGMA_BLOCK, block.getType());
        game.run(20);
        assertEquals(Material.STONE, block.getType());
        assertEquals(0, blocks.size());
    }

    @Test
    void aChunkThatIsNotLoadedGetsThemBackLater() {
        var near = change(0, 20);
        var far = change(5, 20);
        var other = change(5, 0);
        world.loaded = 2;
        game.run(40);
        assertEquals(Material.STONE, near.getType());
        assertEquals(Material.MAGMA_BLOCK, far.getType());
        world.loaded = 16;
        load(4);
        game.run(20);
        assertEquals(Material.MAGMA_BLOCK, far.getType(), "another chunk was loaded");
        load(5);
        assertEquals(Material.STONE, far.getType());
        assertEquals(Material.MAGMA_BLOCK, other.getType(), "this one still belongs to the fight");
        blocks.restore("fight");
        assertEquals(Material.STONE, other.getType());
        assertEquals(0, blocks.size());
    }

    @Test
    void theyStayIfTheyAreNeededAgainBeforeTheirChunkIsLoaded() {
        var block = change(5, 20);
        world.loaded = 2;
        game.run(40);
        world.loaded = 16;
        blocks.change("fight", List.of(block), Bukkit.createBlockData("minecraft:magma_block"), 100);
        load(5);
        assertEquals(Material.MAGMA_BLOCK, block.getType());
        game.run(110);
        assertEquals(Material.STONE, block.getType());
    }

    @Test
    void whatSomebodyElseHasChangedIsLeftAlone() {
        var block = change(0, 20);
        block.setType(Material.GOLD_BLOCK);
        game.run(40);
        assertEquals(Material.GOLD_BLOCK, block.getType());
        assertTrue(blocks.size() == 0);
    }
}
