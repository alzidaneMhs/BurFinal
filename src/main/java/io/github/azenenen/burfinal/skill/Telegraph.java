package io.github.azenenen.burfinal.skill;

import io.github.azenenen.burfinal.config.Node;
import java.util.Locale;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/**
 * The warning before a skill hits.
 *
 * @param outline whether the edge of the area is drawn
 * @param fill    whether the area is filled as well
 * @param title   shown to everybody in the fight, may be empty
 */
public record Telegraph(boolean outline, boolean fill, Particle particle, Color color, Key sound, float volume, float pitch, Component title,
                        Component actionBar) {

    public static final Telegraph DEFAULT = new Telegraph(true, false, Particle.DUST, Color.fromRGB(0xFF3B30), Key.key("block.note_block.bass"), 1, 0.6f,
            Component.empty(), Component.empty());

    public static Telegraph read(Node node) {
        var sound = node.has("sound") ? node.sound("sound") : DEFAULT.sound();
        var telegraph = new Telegraph(node.flag("outline", true), node.flag("fill", false), node.particle("particle", Particle.DUST),
                node.find("color", DEFAULT.color(), Telegraph::color, "a color such as #FF3B30"), sound, (float) node.number("volume", 1, 0, 4),
                (float) node.number("pitch", 0.6, 0.5, 2), node.message("title", ""), node.message("action-bar", ""));
        if (!plain(telegraph.particle())) {
            node.problem("particle", "needs more data than can be given here");
        }
        node.reportUnknown();
        return telegraph;
    }

    public static Color color(String text) {
        try {
            var hex = text.startsWith("#") ? text.substring(1) : text;
            return hex.length() == 6 ? Color.fromRGB(Integer.parseInt(hex.toLowerCase(Locale.ROOT), 16)) : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    /** Whether a particle can be shown with nothing but a color. */
    static boolean plain(Particle particle) {
        return particle.getDataType() == Void.class || particle == Particle.DUST || particle.getDataType() == Color.class
                || particle.getDataType() == Float.class;
    }

    /** Shows one particle that needs no other data than a color. */
    public static void show(Player viewer, Particle particle, Location at, int count, double spread, double speed, Color color) {
        Object data = null;
        if (particle == Particle.DUST) {
            data = new Particle.DustOptions(color, 1.4f);
        } else if (particle.getDataType() == Color.class) {
            data = color;
        } else if (particle.getDataType() == Float.class) {
            data = 0f;
        }
        viewer.spawnParticle(particle, at, count, spread, spread / 2, spread, speed, data, true);
    }
}
