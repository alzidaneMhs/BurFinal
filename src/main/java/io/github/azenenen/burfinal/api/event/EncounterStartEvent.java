package io.github.azenenen.burfinal.api.event;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** A fight is about to begin. If this is cancelled, nothing happens. The player is null if nobody has started it. */
public final class EncounterStartEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String encounter;
    private final Location location;
    private final Player player;
    private boolean cancelled;

    public EncounterStartEvent(String encounter, Location location, Player player) {
        this.encounter = encounter;
        this.location = location;
        this.player = player;
    }

    public String encounter() {
        return encounter;
    }

    public Location location() {
        return location;
    }

    public Player player() {
        return player;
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
