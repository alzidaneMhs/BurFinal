package io.github.azenenen.burfinal.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** One SQLite file and the only thread that uses it. The driver is part of Paper. Nothing in here touches the server. */
public final class Database implements AutoCloseable {

    /** Statements that bring the file from one version to the next. Never change an entry that was released; add a new one. */
    static final List<List<String>> MIGRATIONS = List.of(List.of(
            // One row for every structure that somebody has found or placed.
            """
            CREATE TABLE sites (
                id TEXT PRIMARY KEY, structure TEXT NOT NULL, world TEXT NOT NULL,
                x INTEGER NOT NULL, y INTEGER NOT NULL, z INTEGER NOT NULL,
                wide INTEGER NOT NULL, high INTEGER NOT NULL, deep INTEGER NOT NULL,
                rotation INTEGER NOT NULL, placed INTEGER NOT NULL, created_at INTEGER NOT NULL)""",
            // Everything that is known about a structure besides its place: seals, keys, cooldowns.
            "CREATE TABLE progress (site TEXT NOT NULL, name TEXT NOT NULL, value INTEGER NOT NULL, PRIMARY KEY (site, name))",
            "CREATE TABLE discoveries (player TEXT NOT NULL, kind TEXT NOT NULL, name TEXT NOT NULL, at INTEGER NOT NULL, PRIMARY KEY (player, kind, name))",
            // Since when the current loot counts. The scope is a structure, or a profile for shared times.
            "CREATE TABLE loot_periods (scope TEXT PRIMARY KEY, since INTEGER NOT NULL)",
            """
            CREATE TABLE loot (
                site TEXT NOT NULL, container TEXT NOT NULL, owner TEXT NOT NULL, profile TEXT NOT NULL,
                period INTEGER NOT NULL, created_at INTEGER NOT NULL, items BLOB NOT NULL, PRIMARY KEY (site, container, owner))""",
            """
            CREATE TABLE encounters (
                id TEXT PRIMARY KEY, definition TEXT NOT NULL, site TEXT, world TEXT NOT NULL, state TEXT NOT NULL,
                started_at INTEGER NOT NULL, ended_at INTEGER)""",
            """
            CREATE TABLE contributions (
                encounter TEXT NOT NULL, player TEXT NOT NULL, damage REAL NOT NULL, tanked REAL NOT NULL, objectives REAL NOT NULL,
                seconds INTEGER NOT NULL, score REAL NOT NULL, PRIMARY KEY (encounter, player))""",
            // The primary key is what makes a second reward for the same fight impossible.
            """
            CREATE TABLE rewards (
                encounter TEXT NOT NULL, player TEXT NOT NULL, definition TEXT NOT NULL, created_at INTEGER NOT NULL,
                claimed_at INTEGER, experience INTEGER NOT NULL, items BLOB NOT NULL, commands TEXT NOT NULL, PRIMARY KEY (encounter, player))""",
            "CREATE INDEX rewards_open ON rewards (player, claimed_at)",
            "CREATE TABLE lockouts (player TEXT NOT NULL, definition TEXT NOT NULL, until INTEGER NOT NULL, PRIMARY KEY (player, definition))",
            "CREATE TABLE schedules (id TEXT PRIMARY KEY, last_run INTEGER NOT NULL)",
            "CREATE TABLE snapshots (site TEXT PRIMARY KEY, blocks BLOB NOT NULL)",
            // Blocks that are only changed for a while, so that they come back after a crash.
            """
            CREATE TABLE blocks (
                world TEXT NOT NULL, x INTEGER NOT NULL, y INTEGER NOT NULL, z INTEGER NOT NULL, owner TEXT NOT NULL,
                original TEXT NOT NULL, placed TEXT NOT NULL, PRIMARY KEY (world, x, y, z))""",
            "CREATE TABLE audit (id INTEGER PRIMARY KEY AUTOINCREMENT, at INTEGER NOT NULL, actor TEXT NOT NULL, action TEXT NOT NULL, target TEXT NOT NULL, result TEXT NOT NULL)"));

    /** Work that needs the file. */
    @FunctionalInterface
    public interface Query<T> {
        T run(Sql sql) throws SQLException;
    }

    /** Reads one row. */
    @FunctionalInterface
    public interface Row<T> {
        T read(ResultSet row) throws SQLException;
    }

    /** Statements with values. All of them are prepared statements. */
    public static final class Sql {

        private final Connection connection;

        private Sql(Connection connection) {
            this.connection = connection;
        }

        private PreparedStatement prepare(String statement, Object... values) throws SQLException {
            var prepared = connection.prepareStatement(statement);
            prepared.setQueryTimeout(20);
            for (int i = 0; i < values.length; i++) {
                prepared.setObject(i + 1, values[i]);
            }
            return prepared;
        }

        public int run(String statement, Object... values) throws SQLException {
            try (var prepared = prepare(statement, values)) {
                return prepared.executeUpdate();
            }
        }

        public <T> List<T> all(String statement, Row<T> row, Object... values) throws SQLException {
            try (var prepared = prepare(statement, values); var result = prepared.executeQuery()) {
                var rows = new ArrayList<T>();
                while (result.next()) {
                    rows.add(row.read(result));
                }
                return rows;
            }
        }

        public <T> Optional<T> one(String statement, Row<T> row, Object... values) throws SQLException {
            return all(statement, row, values).stream().findFirst();
        }
    }

    private final Path file;
    private final Connection connection;
    private final AtomicLong failures = new AtomicLong();
    private final ExecutorService thread = Executors.newSingleThreadExecutor(task -> {
        var created = new Thread(task, "BurFinal storage");
        created.setDaemon(true);
        return created;
    });

    private Database(Path file, Connection connection) {
        this.file = file;
        this.connection = connection;
    }

    /** Opens the file, creates it if necessary and brings it up to date. */
    public static Database open(Path file) throws SQLException, IOException {
        return open(file, MIGRATIONS);
    }

    static Database open(Path file, List<List<String>> migrations) throws SQLException, IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("This server has no SQLite driver", exception);
        }
        var connection = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
        try (var statement = connection.createStatement()) {
            statement.execute("PRAGMA busy_timeout = 5000");
            statement.execute("PRAGMA journal_mode = WAL");
            // Everything is written before a change counts as saved, also if the computer crashes.
            statement.execute("PRAGMA synchronous = FULL");
            migrate(file, connection, migrations);
        } catch (SQLException | IOException | RuntimeException exception) {
            connection.close();
            throw exception;
        }
        return new Database(file, connection);
    }

    private static void migrate(Path file, Connection connection, List<List<String>> migrations) throws SQLException, IOException {
        int version;
        try (var statement = connection.createStatement(); var result = statement.executeQuery("PRAGMA user_version")) {
            version = result.next() ? result.getInt(1) : 0;
        }
        if (version > migrations.size()) {
            throw new SQLException(file.getFileName() + " was written by a newer version of BurFinal (format " + version
                    + ", this version knows up to " + migrations.size() + ")");
        }
        if (version > 0 && version < migrations.size()) {
            try (var statement = connection.createStatement()) {
                statement.execute("PRAGMA wal_checkpoint(TRUNCATE)");
            }
            Files.copy(file, file.resolveSibling(file.getFileName() + ".v" + version + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        }
        for (int next = version; next < migrations.size(); next++) {
            connection.setAutoCommit(false);
            try (var statement = connection.createStatement()) {
                for (var sql : migrations.get(next)) {
                    statement.execute(sql);
                }
                statement.execute("PRAGMA user_version = " + (next + 1));
                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    /**
     * Runs work on the storage thread, all of it or nothing. Whatever is done with the result must go back to the main
     * thread first.
     */
    public <T> CompletableFuture<T> submit(Query<T> work) {
        var future = new CompletableFuture<T>();
        try {
            thread.execute(() -> {
                try {
                    future.complete(transaction(work));
                } catch (SQLException | RuntimeException exception) {
                    failures.incrementAndGet();
                    future.completeExceptionally(exception);
                }
            });
        } catch (RuntimeException exception) {
            future.completeExceptionally(exception);
        }
        return future;
    }

    private <T> T transaction(Query<T> work) throws SQLException {
        connection.setAutoCommit(false);
        try {
            var result = work.run(new Sql(connection));
            connection.commit();
            return result;
        } catch (SQLException | RuntimeException exception) {
            try {
                connection.rollback();
            } catch (SQLException failure) {
                exception.addSuppressed(failure);
            }
            throw exception;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    public long failures() {
        return failures.get();
    }

    public Path file() {
        return file;
    }

    /** Waits for the work that is left, but not forever. */
    @Override
    public void close() throws SQLException {
        thread.shutdown();
        try {
            if (!thread.awaitTermination(15, TimeUnit.SECONDS)) {
                thread.shutdownNow();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        connection.close();
    }
}
