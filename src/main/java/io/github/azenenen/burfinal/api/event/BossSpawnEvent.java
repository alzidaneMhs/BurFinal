package io.github.azenenen.burfinal.api.event;

import io.github.azenenen.burfinal.api.BossInfo;
import org.bukkit.Location;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** A boss is about to appear. If this is cancelled, it does not. */
public final class BossSpawnEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final BossInfo boss;
    private final Location location;
    private boolean cancelled;

    public BossSpawnEvent(BossInfo boss, Location location) {
        this.boss = boss;
        this.location = location;
    }

    public BossInfo boss() {
        return boss;
    }

    public Location location() {
        return location;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
