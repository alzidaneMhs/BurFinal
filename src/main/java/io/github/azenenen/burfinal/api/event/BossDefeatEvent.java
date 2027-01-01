package io.github.azenenen.burfinal.api.event;

import io.github.azenenen.burfinal.api.BossSnapshot;
import io.github.azenenen.burfinal.api.EncounterSnapshot;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Players have defeated a boss. Called once for each boss. */
public final class BossDefeatEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final BossSnapshot boss;
    private final EncounterSnapshot encounter;

    public BossDefeatEvent(BossSnapshot boss, EncounterSnapshot encounter) {
        this.boss = boss;
        this.encounter = encounter;
    }

    public BossSnapshot boss() {
        return boss;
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
