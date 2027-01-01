package io.github.azenenen.burfinal.api.event;

import io.github.azenenen.burfinal.api.BossSnapshot;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** A boss is about to use a skill. If this is cancelled, it does something else. */
public final class BossSkillEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final BossSnapshot boss;
    private final String skill;
    private boolean cancelled;

    public BossSkillEvent(BossSnapshot boss, String skill) {
        this.boss = boss;
        this.skill = skill;
    }

    public BossSnapshot boss() {
        return boss;
    }

    public String skill() {
        return skill;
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
