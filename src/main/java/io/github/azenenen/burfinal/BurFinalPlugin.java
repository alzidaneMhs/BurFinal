package io.github.azenenen.burfinal;

import io.github.azenenen.burfinal.command.BurFinalCommand;
import io.github.azenenen.burfinal.worldgen.EmbeddedPack;
import io.github.azenenen.burfinal.worldgen.WorldgenInspector;
import io.github.azenenen.burfinal.worldgen.WorldgenReport;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.List;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.java.JavaPlugin;

/** Creates all parts of the plugin and connects them. */
public final class BurFinalPlugin extends JavaPlugin implements Listener {

    private final EmbeddedPack pack;
    private WorldgenInspector worldgen;

    public BurFinalPlugin(EmbeddedPack pack) {
        this.pack = pack;
    }

    @Override
    public void onEnable() {
        worldgen = new WorldgenInspector(getServer(), pack);
        getServer().getPluginManager().addPermission(new Permission(BurFinalCommand.WORLDGEN_STATUS,
                "See whether the world generation works.", PermissionDefault.OP));
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> event.registrar()
                .register(BurFinalCommand.create(worldgen::inspect), "BurFinal commands.", List.of("bf")));
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        getServer().getPluginManager().removePermission(BurFinalCommand.WORLDGEN_STATUS);
    }

    /** Every world is loaded at this point. */
    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        var report = worldgen.inspect();
        for (var line : report.lines()) {
            switch (line.result()) {
                case OK -> getComponentLogger().info("[OK] {}", line.text());
                case WARNING -> getComponentLogger().warn("[WARNING] {}", line.text());
                case PROBLEM -> getComponentLogger().error("[PROBLEM] {}", line.text());
            }
        }
        if (report.healthy()) {
            getComponentLogger().info("The world generation is loaded. That it looks right has to be checked in the game.");
        } else {
            getComponentLogger().error("The world generation does not work. Other parts of BurFinal are not affected.");
        }
    }
}
