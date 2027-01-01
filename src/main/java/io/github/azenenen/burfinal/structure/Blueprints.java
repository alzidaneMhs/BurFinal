package io.github.azenenen.burfinal.structure;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.azenenen.burfinal.config.Node;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;

/** Reads {@code structure-index.json}. */
public final class Blueprints {

    private Blueprints() {}

    /** Only the tiers. Unlike the blocks, they can be read before the server exists. */
    public static Map<String, Tier> tiers() throws IOException {
        var result = new LinkedHashMap<String, Tier>();
        for (var entry : json().entrySet()) {
            result.put(Node.full(entry.getKey()), Tier.valueOf(entry.getValue().getAsJsonObject().get("tier").getAsString()));
        }
        return result;
    }

    /** All structures of the plugin by ID, for example {@code burfinal:rift_obelisk}. */
    public static Map<String, Blueprint> load() throws IOException {
        var result = new LinkedHashMap<String, Blueprint>();
        for (var entry : json().entrySet()) {
            var id = Node.full(entry.getKey());
            result.put(id, read(id, entry.getValue().getAsJsonObject()));
        }
        return Collections.unmodifiableMap(result);
    }

    private static JsonObject json() throws IOException {
        try (var stream = Blueprints.class.getResourceAsStream("/structure-index.json")) {
            if (stream == null) {
                throw new IOException("structure-index.json is missing in the plugin");
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static Blueprint read(String id, JsonObject json) {
        var size = json.getAsJsonArray("size");
        var templates = new ArrayList<String>();
        json.getAsJsonArray("templates").forEach(name -> templates.add(name.getAsString()));
        var joints = new ArrayList<Blueprint.Joint>();
        rows(json, "joints").forEach(row -> joints.add(new Blueprint.Joint(spot(row), row.get(3).getAsString())));
        var prints = new ArrayList<Blueprint.Print>();
        rows(json, "prints").forEach(row -> prints.add(new Blueprint.Print(spot(row), Material.matchMaterial(row.get(3).getAsString()))));
        var rooms = rows(json, "rooms").stream().map(Blueprints::spot).toList();
        var chests = new ArrayList<Blueprint.Chest>();
        rows(json, "chests").forEach(row -> chests.add(new Blueprint.Chest(spot(row), row.get(3).getAsString())));
        var markers = new HashMap<String, List<Blueprint.Spot>>();
        for (var role : json.getAsJsonObject("markers").entrySet()) {
            var spots = new ArrayList<Blueprint.Spot>();
            role.getValue().getAsJsonArray().forEach(row -> spots.add(spot(row.getAsJsonArray())));
            markers.put(role.getKey(), List.copyOf(spots));
        }
        var boss = json.get("boss");
        return new Blueprint(id, json.get("dimension").getAsString(), Tier.valueOf(json.get("tier").getAsString()), json.get("place").getAsString(),
                json.get("theme").getAsString(), size.get(0).getAsInt(), size.get(1).getAsInt(), size.get(2).getAsInt(),
                json.get("ground").getAsInt(), boss.isJsonNull() ? null : Node.full(boss.getAsString()), List.copyOf(templates), List.copyOf(joints),
                List.copyOf(prints), rooms, Map.copyOf(markers), List.copyOf(chests), json.get("set").getAsString(), json.get("weight").getAsInt());
    }

    private static List<JsonArray> rows(JsonObject json, String name) {
        var rows = new ArrayList<JsonArray>();
        json.getAsJsonArray(name).forEach(row -> rows.add(row.getAsJsonArray()));
        return rows;
    }

    private static Blueprint.Spot spot(JsonArray row) {
        return new Blueprint.Spot(row.get(0).getAsInt(), row.get(1).getAsInt(), row.get(2).getAsInt());
    }
}
