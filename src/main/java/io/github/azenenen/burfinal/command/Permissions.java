package io.github.azenenen.burfinal.command;

import io.github.azenenen.burfinal.guide.Guide;
import java.util.List;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

/** Every permission of BurFinal. Each command has its own one. */
public final class Permissions {

    static final String HELP = "burfinal.command.help";
    static final String REWARDS = "burfinal.command.rewards";
    static final String JOURNAL = "burfinal.command.journal";
    static final String GUIDE = Guide.READ;
    static final String TRACK = Guide.TRACK;
    static final String WORLD_LEAVE = "burfinal.command.world.leave";
    static final String WORLD_ENTER = Guide.TRAVEL;
    static final String RELOAD = "burfinal.admin.reload";
    static final String SPAWN = "burfinal.admin.spawn";
    static final String DESPAWN = "burfinal.admin.despawn";
    static final String LIST = "burfinal.admin.list";
    static final String INFO = "burfinal.admin.info";
    static final String ENCOUNTER = "burfinal.admin.encounter";
    static final String DEBUG = "burfinal.admin.debug";
    static final String STATUS = "burfinal.admin.status";
    static final String GIVE = "burfinal.admin.give";
    static final String STRUCTURE_LIST = "burfinal.admin.structure.list";
    static final String STRUCTURE_INFO = "burfinal.admin.structure.info";
    static final String STRUCTURE_LOCATE = "burfinal.admin.structure.locate";
    static final String STRUCTURE_SPAWN = "burfinal.admin.structure.spawn";
    static final String STRUCTURE_REMOVE = "burfinal.admin.structure.remove";
    static final String STRUCTURE_REPAIR = "burfinal.admin.structure.repair";
    static final String STRUCTURE_RELOAD = "burfinal.admin.structure.reload";
    static final String DUNGEON_LIST = "burfinal.admin.dungeon.list";
    static final String DUNGEON_ENTER = "burfinal.admin.dungeon.enter";
    static final String DUNGEON_RESET = "burfinal.admin.dungeon.reset";
    static final String LOOT_STATUS = "burfinal.admin.loot.status";
    static final String LOOT_RESET = "burfinal.admin.loot.reset";
    static final String WORLDGEN_STATUS = "burfinal.admin.worldgen.status";
    static final String WORLDGEN_VALIDATE = "burfinal.admin.worldgen.validate";
    static final String DISCOVER = "burfinal.admin.discover";
    static final String BIOME_LIST = "burfinal.admin.biome.list";
    static final String BIOME_INFO = "burfinal.admin.biome.info";
    static final String BIOME_LOCATE = "burfinal.admin.biome.locate";
    static final String BIOME_RELOAD = "burfinal.admin.biome.reload";
    static final String WORLD_CREATE = "burfinal.admin.world.create";

    private static Permission everybody(String name, String description) {
        return new Permission(name, description, PermissionDefault.TRUE);
    }

    private static Permission admin(String name, String description) {
        return new Permission(name, description, PermissionDefault.OP);
    }

    static final List<Permission> ALL = List.of(
            everybody(HELP, "See the help."),
            everybody(REWARDS, "Collect rewards that did not fit into the inventory."),
            everybody(JOURNAL, "See which structures and biomes you have found."),
            everybody(GUIDE, "Read the guide."),
            everybody(TRACK, "Be shown the way to a building."),
            everybody(WORLD_LEAVE, "Leave the worlds of BurFinal."),
            admin(WORLD_ENTER, "Enter the worlds of BurFinal by command, even if guide.travel-for-everyone is turned off."),
            admin(RELOAD, "Read all files again."),
            admin(SPAWN, "Let a boss appear."),
            admin(DESPAWN, "Remove bosses."),
            admin(LIST, "See all bosses, fights and schedules."),
            admin(INFO, "See details about a boss or a fight."),
            admin(ENCOUNTER, "Start and stop fights."),
            admin(DEBUG, "Turn detailed messages in the console on and off."),
            admin(STATUS, "See the state of the plugin."),
            admin(GIVE, "Get items of BurFinal."),
            admin(STRUCTURE_LIST, "See all structures."),
            admin(STRUCTURE_INFO, "See details about a structure."),
            admin(STRUCTURE_LOCATE, "Search for a structure."),
            admin(STRUCTURE_SPAWN, "Build a structure."),
            admin(STRUCTURE_REMOVE, "Remove a structure that was built by a command."),
            admin(STRUCTURE_REPAIR, "Make a building of the world whole again."),
            admin(STRUCTURE_RELOAD, "Read the files again."),
            admin(DUNGEON_LIST, "See all dungeons."),
            admin(DUNGEON_ENTER, "Bring players into a dungeon."),
            admin(DUNGEON_RESET, "Reset a dungeon."),
            admin(LOOT_STATUS, "See when chests are filled again."),
            admin(LOOT_RESET, "Fill chests again at once."),
            admin(WORLDGEN_STATUS, "See whether the world generation works."),
            admin(WORLDGEN_VALIDATE, "Check everything that belongs to the world generation."),
            admin(DISCOVER, "Count a structure as found for a player."),
            admin(BIOME_LIST, "See all biomes."),
            admin(BIOME_INFO, "See details about a biome."),
            admin(BIOME_LOCATE, "Search for a biome."),
            admin(BIOME_RELOAD, "Read the files again."),
            admin(WORLD_CREATE, "See how the worlds of BurFinal are created."),
            admin("burfinal.admin.loot.break", "Break the chests of structures."),
            admin("burfinal.admin.build", "Build while a fight is going on, and take altars and seals away."));

    private Permissions() {}

    public static void register(PluginManager plugins) {
        ALL.stream().filter(permission -> plugins.getPermission(permission.getName()) == null).forEach(plugins::addPermission);
    }

    public static void unregister(PluginManager plugins) {
        ALL.forEach(permission -> plugins.removePermission(permission.getName()));
    }
}
