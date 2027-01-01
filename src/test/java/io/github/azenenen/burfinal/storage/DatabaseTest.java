package io.github.azenenen.burfinal.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseTest {

    @TempDir
    Path folder;
    private Path file;

    @BeforeEach
    void choose() {
        file = folder.resolve("data/burfinal.db");
    }

    private static List<List<String>> later(String... statements) {
        var all = new ArrayList<>(Database.MIGRATIONS);
        all.add(List.of(statements));
        return all;
    }

    private static int count(Database database, String table) throws Exception {
        return database.submit(sql -> sql.one("SELECT COUNT(*) FROM " + table, row -> row.getInt(1)).orElseThrow()).get();
    }

    private void fill() throws Exception {
        try (var database = Database.open(file)) {
            database.submit(sql -> sql.run("INSERT INTO discoveries VALUES ('a', 'BIOME', 'x', 1)")).get();
        }
    }

    @Test
    void everythingIsStillThereAfterwards() throws Exception {
        fill();
        try (var database = Database.open(file)) {
            assertEquals(1, count(database, "discoveries"));
        }
        assertEquals(List.of("burfinal.db"), names(), "nothing is left over, and there was no reason for a backup");
    }

    private List<String> names() throws Exception {
        try (var files = Files.list(file.getParent())) {
            return files.map(path -> path.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    void aNewerFormatKeepsTheDataAndABackup() throws Exception {
        fill();
        try (var database = Database.open(file, later("ALTER TABLE discoveries ADD COLUMN note TEXT NOT NULL DEFAULT 'old'"))) {
            assertEquals("old", database.submit(sql -> sql.one("SELECT note FROM discoveries", row -> row.getString(1)).orElseThrow()).get());
        }
        var backup = file.resolveSibling("burfinal.db.v" + Database.MIGRATIONS.size() + ".bak");
        Files.copy(backup, folder.resolve("old.db"));
        try (var database = Database.open(folder.resolve("old.db"))) {
            assertEquals(1, count(database, "discoveries"));
        }
        // This version does not touch a file that it does not understand.
        assertTrue(assertThrows(SQLException.class, () -> Database.open(file)).getMessage().contains("newer version"));
    }

    @Test
    void aStepThatFailsChangesNothing() throws Exception {
        fill();
        assertThrows(SQLException.class, () -> Database.open(file, later("DELETE FROM discoveries", "THIS IS NOT SQL")));
        try (var database = Database.open(file)) {
            assertEquals(1, count(database, "discoveries"));
        }
    }

    @Test
    void workIsDoneCompletelyOrNotAtAll() throws Exception {
        try (var database = Database.open(file)) {
            var failed = database.submit(sql -> {
                sql.run("INSERT INTO loot_periods VALUES ('a', 1)");
                return sql.run("INSERT INTO loot_periods VALUES ('a', 2)");
            });
            assertThrows(ExecutionException.class, failed::get);
            assertEquals(0, count(database, "loot_periods"));
            assertEquals(1, database.failures());
        }
    }

    /** Names of players and files are never part of a statement. */
    @Test
    void valuesAreNeverRead() throws Exception {
        try (var database = Database.open(file)) {
            var name = "'); DROP TABLE loot_periods; --";
            database.submit(sql -> sql.run("INSERT INTO loot_periods VALUES (?, ?)", name, 1)).get();
            assertEquals(name, database.submit(sql -> sql.one("SELECT scope FROM loot_periods", row -> row.getString(1)).orElseThrow()).get());
        }
    }

    @Test
    void theRestIsWrittenBeforeItCloses() throws Exception {
        CompletableFuture<Integer> last = null;
        try (var database = Database.open(file)) {
            for (int i = 0; i < 50; i++) {
                var number = i;
                last = database.submit(sql -> sql.run("INSERT INTO loot_periods VALUES (?, 1)", "scope" + number));
            }
        }
        assertEquals(1, last.get());
        try (var database = Database.open(file)) {
            assertEquals(50, count(database, "loot_periods"));
        }
        var closed = Database.open(file);
        closed.close();
        assertThrows(ExecutionException.class, closed.submit(sql -> 1)::get);
    }
}
