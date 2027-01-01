package io.github.azenenen.burfinal.biome;

import io.github.azenenen.burfinal.config.Node;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Conditions on a place and moment. Every one that is not written in the file is always met. */
public record When(Time time, Weather weather, Boolean sky, int lightBelow, double yAbove, double yBelow, Boolean sprinting, double falling) {

    public enum Time { ANY, DAY, NIGHT }

    public enum Weather { ANY, CLEAR, STORM, THUNDER }

    public static final When ALWAYS = new When(Time.ANY, Weather.ANY, null, 16, -10_000, 10_000, null, 0);

    public static When read(Node node) {
        var when = new When(node.option("time", Time.class, Time.ANY), node.option("dimension-weather", Weather.class, Weather.ANY),
                node.has("sky") ? node.flag("sky", true) : null, node.whole("light-below", 16, 1, 16),
                node.number("y-above", -10_000, -10_000, 10_000), node.number("y-below", 10_000, -10_000, 10_000),
                node.has("sprinting") ? node.flag("sprinting", true) : null, node.number("falling", 0, 0, 1_000));
        node.reportUnknown();
        return when;
    }

    /** Whether the world and the place fit. Does not look at the player. */
    public boolean at(Location location) {
        return time(location.getWorld()) && weather(location.getWorld())
                && location.getY() > yAbove && location.getY() < yBelow
                && (lightBelow > 15 || location.getBlock().getLightLevel() < lightBelow)
                && (sky == null || sky == underSky(location));
    }

    public boolean test(Player player) {
        return (sprinting == null || sprinting == player.isSprinting()) && player.getFallDistance() >= falling && at(player.getLocation());
    }

    public static boolean underSky(Location location) {
        return location.getWorld().getHighestBlockYAt(location.getBlockX(), location.getBlockZ(), HeightMap.MOTION_BLOCKING) <= location.getY();
    }

    private boolean time(World world) {
        var night = world.getTime() >= 13_000 && world.getTime() < 23_000;
        return time == Time.ANY || (time == Time.NIGHT) == night;
    }

    private boolean weather(World world) {
        return switch (weather) {
            case ANY -> true;
            case CLEAR -> !world.hasStorm();
            case STORM -> world.hasStorm();
            case THUNDER -> world.hasStorm() && world.isThundering();
        };
    }
}
