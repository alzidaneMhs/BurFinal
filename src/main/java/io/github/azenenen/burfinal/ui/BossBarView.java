package io.github.azenenen.burfinal.ui;

import io.github.azenenen.burfinal.boss.Boss;
import io.github.azenenen.burfinal.boss.BossDefinition;
import io.github.azenenen.burfinal.encounter.Encounter;
import io.github.azenenen.burfinal.phase.Phase;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** The bar on the screen. It only sends something if there is something new to see. */
public final class BossBarView {

    private static final int EVERY = 4;

    private final BossDefinition definition;
    private final BossBar bar;
    private final Set<UUID> viewers = new HashSet<>();
    private String casting;
    private boolean shielded;
    private boolean stale;

    public BossBarView(BossDefinition definition) {
        this.definition = definition;
        var look = definition.bar();
        this.bar = BossBar.bossBar(definition.name(), 1, look.color(), look.overlay());
        if (look.darkens()) {
            bar.addFlag(BossBar.Flag.DARKEN_SCREEN);
        }
        if (look.fog()) {
            bar.addFlag(BossBar.Flag.CREATE_WORLD_FOG);
        }
    }

    public void phase(Phase phase) {
        bar.color(phase.color() == null ? definition.bar().color() : phase.color());
    }

    public void update(Encounter encounter, Boss boss, long age) {
        if (!definition.bar().shown() || age % EVERY != 0) {
            return;
        }
        var progress = (float) Math.clamp(boss.percent() / 100, 0, 1);
        // Less than half a pixel is not worth a packet.
        if (Math.abs(progress - bar.progress()) > 0.0025 || progress == 0 || progress == 1 && bar.progress() != 1) {
            bar.progress(progress);
        }
        var skill = boss.casting() == null ? null : boss.casting().name();
        var protectedNow = boss.shieldLeft() > 0 || boss.guarded();
        if (!java.util.Objects.equals(skill, casting) || protectedNow != shielded || stale) {
            casting = skill;
            shielded = protectedNow;
            stale = false;
            var name = definition.name();
            if (protectedNow) {
                name = Component.text("⛨ ", NamedTextColor.AQUA).append(name);
            }
            bar.name(skill == null ? name : name.append(Component.text("  " + skill, NamedTextColor.GRAY)));
        }
        if (age % 20 == 0 || viewers.isEmpty()) {
            view(encounter.audience(), boss);
        }
    }

    private void view(List<Player> audience, Boss boss) {
        var here = boss.location();
        var range = definition.bar().range() * definition.bar().range();
        var now = new HashSet<UUID>();
        for (var player : audience) {
            if (player.getWorld().equals(here.getWorld()) && player.getLocation().distanceSquared(here) <= range) {
                now.add(player.getUniqueId());
                if (viewers.add(player.getUniqueId())) {
                    player.showBossBar(bar);
                }
            }
        }
        viewers.removeIf(id -> {
            if (now.contains(id)) {
                return false;
            }
            var player = Bukkit.getPlayer(id);
            if (player != null) {
                player.hideBossBar(bar);
            }
            return true;
        });
    }

    public void clear() {
        for (var id : viewers) {
            var player = Bukkit.getPlayer(id);
            if (player != null) {
                player.hideBossBar(bar);
            }
        }
        viewers.clear();
    }
}
