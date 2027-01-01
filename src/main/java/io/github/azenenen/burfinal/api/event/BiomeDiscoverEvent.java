package io.github.azenenen.burfinal.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** A player has come into a biome of BurFinal for the first time. */
public final class BiomeDiscoverEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final String biome;
    private final String name;

    public BiomeDiscoverEvent(Player player, String biome, String name) {
        this.player = player;
        this.biome = biome;
        this.name = name;
    }

    public Player player() {
        return player;
    }

    public String biome() {
        return biome;
    }

    public String name() {
        return name;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
