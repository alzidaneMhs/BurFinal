package io.github.azenenen.burfinal.api.event;

import io.github.azenenen.burfinal.api.StructureInfo;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** A player has found a structure for the first time. */
public final class StructureDiscoverEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final StructureInfo structure;
    private final Location location;

    public StructureDiscoverEvent(Player player, StructureInfo structure, Location location) {
        this.player = player;
        this.structure = structure;
        this.location = location;
    }

    public Player player() {
        return player;
    }

    public StructureInfo structure() {
        return structure;
    }

    public Location location() {
        return location;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
