package io.github.azenenen.burfinal.config;

import io.github.azenenen.burfinal.util.Text;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.ParsingException;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

/**
 * One section of a configuration file. Reading a wrong value notes a problem with its exact place and returns
 * the default, so that all mistakes are found at once.
 */
public final class Node {

    public static final String NAMESPACE = "burfinal";
    private static final Pattern DURATION = Pattern.compile("(\\d+(?:\\.\\d+)?)(t|s|m|h|d)");
    private static final Pattern ID = Pattern.compile("([a-z0-9_.-]+:)?[a-z0-9_./-]+");
    private static final Pattern SPAN = Pattern.compile("(\\d+(?:\\.\\d+)?)(?:\\s*-\\s*(\\d+(?:\\.\\d+)?))?");

    private final ConfigurationSection section;
    private final String file;
    private final String path;
    private final List<Problem> problems;
    private final Set<String> read = new HashSet<>();

    public Node(ConfigurationSection section, String file, String path, List<Problem> problems) {
        this.section = section;
        this.file = file;
        this.path = path;
        this.problems = problems;
    }

    public String file() {
        return file;
    }

    public void problem(String key, String message) {
        problems.add(new Problem(file, join(key), message));
    }

    /** Whether anything read so far with this list of problems was wrong. */
    public boolean broken() {
        return !problems.isEmpty();
    }

    private String join(String key) {
        return path.isEmpty() || key.isEmpty() ? path + key : path + "." + key;
    }

    private Object raw(String key) {
        read.add(key);
        return section.get(key);
    }

    public boolean has(String key) {
        return raw(key) != null;
    }

    public Set<String> keys() {
        return section.getKeys(false);
    }

    /** The section below this one. It is empty if it does not exist. */
    public Node child(String key) {
        var value = raw(key);
        var below = value instanceof ConfigurationSection ? section.getConfigurationSection(key) : null;
        if (value != null && below == null) {
            problem(key, "must be a section with settings below it");
        }
        return new Node(below == null ? new MemoryConfiguration() : below, file, join(key), problems);
    }

    /** The sections in a list. */
    public List<Node> children(String key) {
        var value = raw(key);
        var nodes = new ArrayList<Node>();
        if (value == null) {
            return nodes;
        }
        if (!(value instanceof List<?> list)) {
            problem(key, "must be a list");
            return nodes;
        }
        for (int i = 0; i < list.size(); i++) {
            var name = key + "[" + (i + 1) + "]";
            if (list.get(i) instanceof Map<?, ?> map) {
                nodes.add(new Node(new MemoryConfiguration().createSection("entry", map), file, join(name), problems));
            } else {
                problem(name, "must have settings such as \"type: ...\"");
            }
        }
        return nodes;
    }

    public String text(String key, String fallback) {
        var value = raw(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof ConfigurationSection || value instanceof List<?>) {
            problem(key, "must be a text");
            return fallback;
        }
        return value.toString();
    }

    public String requiredText(String key) {
        var value = text(key, "");
        if (value.isBlank()) {
            problem(key, "is missing");
        }
        return value;
    }

    /** A text with MiniMessage tags. */
    public Component message(String key, String fallback) {
        var value = text(key, fallback);
        if (value == null || value.isEmpty()) {
            return Component.empty();
        }
        try {
            return Text.MINI.deserialize(value);
        } catch (ParsingException exception) {
            problem(key, "has a wrong MiniMessage tag");
            return Component.text(value);
        }
    }

    /** An ID such as {@code burfinal:null_herald}. The namespace of the plugin can be left out. */
    public String id(String key) {
        var value = text(key, null);
        return value == null ? null : checkedId(key, value);
    }

    public String requiredId(String key) {
        var value = requiredText(key);
        return value.isBlank() ? NAMESPACE + ":unknown" : checkedId(key, value);
    }

    private String checkedId(String key, String value) {
        if (!ID.matcher(value).matches()) {
            problem(key, "\"" + value + "\" is not a valid ID. Only a-z, 0-9, _, -, . and / are allowed");
            return NAMESPACE + ":unknown";
        }
        return full(value);
    }

    public static String full(String id) {
        return id.indexOf(':') < 0 ? NAMESPACE + ":" + id : id;
    }

    public List<String> ids(String key) {
        return texts(key).stream().map(value -> checkedId(key, value)).toList();
    }

    public List<String> texts(String key) {
        var value = raw(key);
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        if (value instanceof String text) {
            return List.of(text);
        }
        problem(key, "must be a list, for example [a, b]");
        return List.of();
    }

    public boolean flag(String key, boolean fallback) {
        var value = raw(key);
        if (value == null || value instanceof Boolean) {
            return value == null ? fallback : (Boolean) value;
        }
        problem(key, "must be true or false");
        return fallback;
    }

    public double number(String key, double fallback, double min, double max) {
        var value = raw(key);
        if (value == null) {
            return fallback;
        }
        // Infinity and "not a number" are outside of every range.
        if (value instanceof Number number && number.doubleValue() >= min && number.doubleValue() <= max) {
            return number.doubleValue();
        }
        problem(key, "must be a number from " + Text.number(min) + " to " + Text.number(max));
        return fallback;
    }

    public double requiredNumber(String key, double min, double max) {
        if (!has(key)) {
            problem(key, "is missing");
        }
        return number(key, Math.clamp(0, min, max), min, max);
    }

    public int whole(String key, int fallback, int min, int max) {
        var value = raw(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Integer number && number >= min && number <= max) {
            return number;
        }
        problem(key, "must be a whole number from " + min + " to " + max);
        return fallback;
    }

    /** Three numbers such as {@code [0, 1.5, 0]}. */
    public double[] vector(String key, double x, double y, double z) {
        var value = raw(key);
        if (value == null) {
            return new double[] {x, y, z};
        }
        if (value instanceof List<?> list && list.size() == 3 && list.stream().allMatch(part ->
                part instanceof Number number && Math.abs(number.doubleValue()) <= 100_000)) {
            return list.stream().mapToDouble(part -> ((Number) part).doubleValue()).toArray();
        }
        problem(key, "must be three numbers such as [0, 1.5, 0]");
        return new double[] {x, y, z};
    }

    /** A number or a range such as 2-5. */
    public Span span(String key, Span fallback, double max) {
        var value = raw(key);
        if (value == null) {
            return fallback;
        }
        var matcher = SPAN.matcher(value.toString());
        if (matcher.matches()) {
            var least = Double.parseDouble(matcher.group(1));
            var most = matcher.group(2) == null ? least : Double.parseDouble(matcher.group(2));
            if (least <= most && most <= max) {
                return new Span(least, most);
            }
        }
        problem(key, "must be a number or a range such as 2-5, up to " + Text.number(max));
        return fallback;
    }

    /** A duration such as 10s in ticks. */
    public int ticks(String key, int fallback) {
        return (int) Math.min(Integer.MAX_VALUE, millis(key, fallback * 50L) / 50);
    }

    /** A duration such as 6h in milliseconds. */
    public long millis(String key, long fallback) {
        var value = raw(key);
        if (value == null) {
            return fallback;
        }
        var matcher = DURATION.matcher(value.toString().toLowerCase(Locale.ROOT));
        if (!matcher.matches()) {
            problem(key, "must be a duration such as 10s, 2m, 6h or 1d");
            return fallback;
        }
        long unit = switch (matcher.group(2)) {
            case "t" -> 50;
            case "s" -> 1_000;
            case "m" -> 60_000;
            case "h" -> 3_600_000;
            default -> 86_400_000;
        };
        return Math.round(Math.min(Double.parseDouble(matcher.group(1)) * unit, 1e14));
    }

    /** One of the values of an enum, written with hyphens or as in Java. */
    public <E extends Enum<E>> E option(String key, Class<E> type, E fallback) {
        var value = text(key, null);
        if (value == null) {
            return fallback;
        }
        var found = constant(type, value);
        if (found == null) {
            problem(key, "must be one of " + constants(type));
            return fallback;
        }
        return found;
    }

    public <E extends Enum<E>> E requiredOption(String key, Class<E> type) {
        if (!has(key)) {
            problem(key, "is missing. It must be one of " + constants(type));
        }
        return option(key, type, type.getEnumConstants()[0]);
    }

    private static <E extends Enum<E>> E constant(Class<E> type, String value) {
        var name = value.replace('-', '_').toUpperCase(Locale.ROOT);
        for (var constant : type.getEnumConstants()) {
            if (constant.name().equals(name)) {
                return constant;
            }
        }
        return null;
    }

    private static <E extends Enum<E>> String constants(Class<E> type) {
        var names = new ArrayList<String>();
        for (var constant : type.getEnumConstants()) {
            names.add(constant.name());
        }
        return String.join(", ", names);
    }

    public Material material(String key, Material fallback) {
        return find(key, fallback, Material::matchMaterial, "an item or block of Minecraft");
    }

    public Particle particle(String key, Particle fallback) {
        return find(key, fallback, name -> constant(Particle.class, name.replace("minecraft:", "")), "a particle of Minecraft");
    }

    /** Something from a registry of the server, such as an effect or an attribute. */
    public <T extends Keyed> T registered(String key, RegistryKey<T> registry, T fallback) {
        return find(key, fallback, name -> {
            var parsed = NamespacedKey.fromString(name.toLowerCase(Locale.ROOT));
            return parsed == null ? null : RegistryAccess.registryAccess().getRegistry(registry).get(parsed);
        }, "a known " + registry.key().value().replace('_', ' '));
    }

    /** The name of a sound. Sounds of resource packs are allowed, so it does not have to be known. */
    public Key sound(String key) {
        return find(key, null, name -> Key.parseable(name) ? Key.key(name) : null, "a sound such as minecraft:block.bell.use");
    }

    /**
     * Looks up a text.
     *
     * @param search returns {@code null} if there is no such thing
     * @param kind   what it should have been, for example "an item"
     */
    public <T> T find(String key, T fallback, Function<String, T> search, String kind) {
        var value = text(key, null);
        if (value == null) {
            return fallback;
        }
        var found = search.apply(value);
        if (found == null) {
            problem(key, "\"" + value + "\" is not " + kind);
            return fallback;
        }
        return found;
    }

    /** Looks up every entry of a list. */
    public <T> Set<T> each(String key, Function<String, T> search, String kind) {
        var all = new LinkedHashSet<T>();
        for (var value : texts(key)) {
            var found = search.apply(value);
            if (found == null) {
                problem(key, "\"" + value + "\" is not " + kind);
            } else {
                all.add(found);
            }
        }
        return all;
    }

    /** Reports settings that nothing has asked for, which are mostly typing mistakes. */
    public void reportUnknown() {
        for (var key : keys()) {
            if (!read.contains(key)) {
                problem(key, "is not a known setting");
            }
        }
    }
}
