package io.github.azenenen.burfinal.api.event;

import io.github.azenenen.burfinal.api.EncounterSnapshot;
import java.util.Map;
import java.util.UUID;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Rewards are about to be given. Remove players from the map, or change their share from 0 to 1. If this is cancelled, nobody gets anything. */
public final class BossRewardEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final EncounterSnapshot encounter;
    private final String table;
    private final Map<UUID, Double> shares;
    private boolean cancelled;

    public BossRewardEvent(EncounterSnapshot encounter, String table, Map<UUID, Double> shares) {
        this.encounter = encounter;
        this.table = table;
        this.shares = shares;
    }

    public EncounterSnapshot encounter() {
        return encounter;
    }

    public String table() {
        return table;
    }

    public Map<UUID, Double> shares() {
        return shares;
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
