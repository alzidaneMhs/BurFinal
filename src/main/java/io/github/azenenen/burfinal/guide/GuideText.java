package io.github.azenenen.burfinal.guide;

import io.github.azenenen.burfinal.config.Node;
import io.github.azenenen.burfinal.util.Text;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.ParsingException;

/**
 * guide.yml: what the book for players says. The lists of bosses, dungeons and ways are not in there, because the plugin writes them itself.
 *
 * @param stories      by the biome that has to be found first
 * @param inscriptions by structure. They are on the stones of buildings without a boss
 * @param experience   what reading an inscription for the first time gives
 */
public record GuideText(Component title, List<Component> steps, List<Component> tale, Map<String, List<Component>> stories, Map<String, Component> inscriptions, int experience) {

    public static GuideText read(Node node) {
        var stories = new LinkedHashMap<String, List<Component>>();
        var below = node.child("stories");
        for (var key : below.keys()) {
            stories.put(Node.full(key), paragraphs(below, key));
        }
        var inscriptions = new LinkedHashMap<String, Component>();
        var stones = node.child("inscriptions");
        for (var key : stones.keys()) {
            inscriptions.put(Node.full(key), stones.message(key, ""));
        }
        var text = new GuideText(node.message("title", "<dark_purple><bold>Wanderer's Guide"), paragraphs(node, "first-steps"), paragraphs(node, "tale"),
                java.util.Collections.unmodifiableMap(stories), java.util.Collections.unmodifiableMap(inscriptions), node.whole("inscription-experience", 40, 0, 10_000));
        node.reportUnknown();
        return text;
    }

    private static List<Component> paragraphs(Node node, String key) {
        var all = new ArrayList<Component>();
        for (var text : node.texts(key)) {
            try {
                var paragraph = Text.MINI.deserialize(text);
                if (Pages.lines(paragraph) > Pages.LINES) {
                    node.problem(key, "has a paragraph that does not fit on one page of a book: \"" + text.substring(0, Math.min(30, text.length())) + "...\"");
                }
                all.add(paragraph);
            } catch (ParsingException exception) {
                node.problem(key, "has a wrong MiniMessage tag");
            }
        }
        return List.copyOf(all);
    }
}
