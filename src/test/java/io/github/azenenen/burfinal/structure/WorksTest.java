package io.github.azenenen.burfinal.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.azenenen.burfinal.Game;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Work on many blocks must not stop the server. */
class WorksTest {

    private final Game game = new Game();
    private final Works works = new Works(game.plugin);

    @AfterEach
    void close() {
        var complaints = game.complaints();
        game.close();
        assertEquals(List.of(), complaints);
    }

    /** Something that needs a millisecond for each of its steps. */
    private CompletableFuture<Void> add(AtomicInteger left) {
        return works.add(game.world, 0, 0, 20, 20, () -> {
            LockSupport.parkNanos(1_000_000);
            return left.decrementAndGet() <= 0;
        });
    }

    @Test
    void itIsSpreadOverManyTicks() {
        var first = new AtomicInteger(30);
        var second = new AtomicInteger(5);
        var done = add(first);
        var after = add(second);
        works.tick();
        assertTrue(first.get() >= 25, "a tick did " + (30 - first.get()) + " steps");
        assertEquals(5, second.get(), "one work after another");
        assertFalse(done.isDone());
        for (int i = 0; i < 100 && works.busy(); i++) {
            works.tick();
        }
        assertTrue(done.isDone() && after.isDone());
        assertFalse(works.busy());
    }

    @Test
    void nothingIsHalfFinishedWhenTheServerStops() {
        var left = new AtomicInteger(40);
        var more = new AtomicInteger(3);
        var done = add(left).thenCompose(nothing -> add(more));
        works.tick();
        works.finish();
        assertTrue(done.isDone());
        assertEquals(0, left.get());
        assertEquals(0, more.get());
    }

    @Test
    void aFailureDoesNotStopTheOthers() {
        var broken = works.add(game.world, 0, 0, 20, 20, () -> {
            throw new IllegalStateException("broken");
        });
        var fine = add(new AtomicInteger(1));
        works.finish();
        assertEquals("broken", assertThrows(ExecutionException.class, broken::get).getCause().getMessage());
        assertTrue(fine.isDone() && !fine.isCompletedExceptionally());
    }
}
