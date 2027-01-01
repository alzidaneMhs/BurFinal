package io.github.azenenen.burfinal.config;

import io.github.azenenen.burfinal.util.Text;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.minimessage.ParsingException;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.ConfigurationSection;

/** messages.yml. Texts that are missing in the file of the server come from the one in the plugin. */
public final class Messages {

    private final Map<String, List<String>> texts;
    private final TagResolver prefix;

    private Messages(Map<String, List<String>> texts) {
        this.texts = texts;
        this.prefix = Placeholder.component("prefix", Text.MINI.deserialize(String.join("", texts.getOrDefault("prefix", List.of("")))));
    }

    public static Messages read(ConfigurationSection file, ConfigurationSection included, List<Problem> problems) {
        var texts = new HashMap<String, List<String>>();
        for (var key : included.getKeys(true)) {
            if (!(included.get(key) instanceof ConfigurationSection)) {
                texts.put(key, lines(included.get(key)));
            }
        }
        for (var key : file.getKeys(true)) {
            var value = file.get(key);
            if (value instanceof ConfigurationSection) {
                continue;
            }
            if (!texts.containsKey(key)) {
                problems.add(new Problem("messages.yml", key, "is not a known text"));
                continue;
            }
            var lines = lines(value);
            try {
                lines.forEach(Text.MINI::deserialize);
                texts.put(key, lines);
            } catch (ParsingException exception) {
                problems.add(new Problem("messages.yml", key, "has a wrong MiniMessage tag"));
            }
        }
        return new Messages(texts);
    }

    private static List<String> lines(Object value) {
        return value instanceof List<?> list ? list.stream().map(String::valueOf).toList()
                : List.of(value == null ? "" : String.valueOf(value));
    }

    private List<String> raw(String key) {
        var lines = texts.get(key);
        if (lines == null) {
            throw new IllegalArgumentException("There is no text " + key);
        }
        return lines;
    }

    /**
     * Fills in a text.
     *
     * @param values names and values in turn. Components are inserted as they are, everything else as plain text
     */
    public Component text(String key, Object... values) {
        return Text.MINI.deserialize(String.join("\n", raw(key)), resolver(values));
    }

    public void send(Audience receiver, String key, Object... values) {
        // An empty text turns a message off.
        if (raw(key).stream().anyMatch(line -> !line.isBlank())) {
            var resolver = resolver(values);
            for (var line : raw(key)) {
                receiver.sendMessage(Text.MINI.deserialize(line, resolver));
            }
        }
    }

    public void actionBar(Audience receiver, String key, Object... values) {
        if (raw(key).stream().anyMatch(line -> !line.isBlank())) {
            receiver.sendActionBar(text(key, values));
        }
    }

    private TagResolver resolver(Object... values) {
        var resolvers = new ArrayList<TagResolver>();
        resolvers.add(prefix);
        for (int i = 0; i < values.length; i += 2) {
            var name = (String) values[i];
            resolvers.add(values[i + 1] instanceof ComponentLike component
                    ? Placeholder.component(name, component)
                    : Placeholder.unparsed(name, String.valueOf(values[i + 1])));
        }
        return TagResolver.resolver(resolvers);
    }
}
