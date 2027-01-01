package io.github.azenenen.burfinal.encounter;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.config.Span;
import io.github.azenenen.burfinal.skill.Minion;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;

/**
 * Something that players have to do before the boss appears.
 *
 * @param marker the role of the places in the structure where it happens
 * @param count  how many of these places, or 0 for all
 * @param item   what is needed at each place, or {@code null}
 * @param within ticks in which everything has to be done, or 0
 * @param time   ticks that it waits
 * @param keep   whether it stays done when everybody leaves
 * @param text   what players read when it begins
 * @param boss   the boss that has to be defeated first
 */
public record Stage(Type type, String marker, int count, Item item, int within, int time, boolean keep, Component text, Component done, List<Wave> waves,
                    String boss) {

    public enum Type {
        /** Touch places of the structure, such as seals, relics or an altar. */
        TOUCH,
        /** Touch them in the order that they show. */
        SEQUENCE,
        /** Defeat guards. */
        WAVES,
        /** Defeat another boss first. */
        BOSS,
        /** A part of the structure opens. */
        OPEN,
        WAIT
    }

    public record Item(String id, int amount, boolean consumed) {}

    public record Wave(List<Group> groups) {}

    public record Group(Minion minion, Span count) {}

    public static Stage read(Node node) {
        var type = node.requiredOption("type", Type.class);
        Item item = null;
        if (node.has("item")) {
            var child = node.child("item");
            item = new Item(child.requiredId("id"), child.whole("amount", 1, 1, 64), child.flag("consumed", true));
            child.reportUnknown();
        }
        var waves = new ArrayList<Wave>();
        for (var wave : node.children("waves")) {
            var groups = new ArrayList<Group>();
            for (var group : wave.children("creatures")) {
                groups.add(new Group(Minion.read(group), group.span("count", Span.ONE, 24)));
                group.reportUnknown();
            }
            if (groups.isEmpty()) {
                wave.problem("creatures", "is missing");
            }
            wave.reportUnknown();
            waves.add(new Wave(List.copyOf(groups)));
        }
        if (type == Type.WAVES && waves.isEmpty()) {
            node.problem("waves", "is missing");
        }
        var marker = node.text("marker", switch (type) {
            case SEQUENCE -> "bell";
            case WAVES -> "guard";
            case OPEN -> "gate";
            default -> "altar";
        });
        var stage = new Stage(type, marker, node.whole("count", 0, 0, 64), item, node.ticks("within", 0), node.ticks("time", type == Type.WAIT ? 60 : 0),
                node.flag("keep", false), node.message("text", ""), node.message("done", ""), List.copyOf(waves), type == Type.BOSS ? node.requiredId("boss") : null);
        node.reportUnknown();
        return stage;
    }
}
