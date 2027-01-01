package io.github.azenenen.burfinal.api.event;

import io.github.azenenen.burfinal.api.EncounterSnapshot;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** A fight is over, whatever its result. The state of the snapshot tells which one. */
public final class EncounterEndEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final EncounterSnapshot encounter;

    public EncounterEndEvent(EncounterSnapshot encounter) {
        this.encounter = encounter;
    }

    public EncounterSnapshot encounter() {
        return encounter;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
