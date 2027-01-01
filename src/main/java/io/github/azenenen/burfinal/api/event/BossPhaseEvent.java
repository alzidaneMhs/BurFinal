package io.github.azenenen.burfinal.api.event;

import io.github.azenenen.burfinal.api.BossSnapshot;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** A boss has begun another phase. */
public final class BossPhaseEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final BossSnapshot boss;
    private final String phase;
    private final int number;

    public BossPhaseEvent(BossSnapshot boss, String phase, int number) {
        this.boss = boss;
        this.phase = phase;
        this.number = number;
    }

    public BossSnapshot boss() {
        return boss;
    }

    public String phase() {
        return phase;
    }

    public int number() {
        return number;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
