package io.github.azenenen.burfinal.command;

import io.github.azenenen.burfinal.storage.Database;
import org.bukkit.command.CommandSender;
import org.slf4j.Logger;

/** Writes down what administrators have changed, in the console and in the database. */
public final class AuditLog {

    private final Database database;
    private final Logger logger;

    public AuditLog(Database database, Logger logger) {
        this.database = database;
        this.logger = logger;
    }

    public void record(CommandSender actor, String action, String target, String result) {
        logger.info("{} used {} on {}: {}.", actor.getName(), action, target, result);
        database.submit(sql -> sql.run("INSERT INTO audit (at, actor, action, target, result) VALUES (?, ?, ?, ?, ?)", System.currentTimeMillis(), actor.getName(), action,
                target, result)).exceptionally(failure -> {
                    logger.error("What {} has done could not be saved.", actor.getName(), failure);
                    return null;
                });
    }
}
