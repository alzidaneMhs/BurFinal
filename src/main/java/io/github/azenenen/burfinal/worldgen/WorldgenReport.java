package io.github.azenenen.burfinal.worldgen;

import java.util.ArrayList;
import java.util.List;

/** What is known about the world generation, in the order in which things can go wrong. */
public record WorldgenReport(List<Line> lines) {

    /** Whether a line is good news. */
    public enum Result { OK, WARNING, PROBLEM }

    /** One checked thing. */
    public record Line(Result result, String text) {}

    /** What the server says. Kept apart from the server so that it can be tested. */
    public record Facts(String brand, String version, String build, boolean paper, String packName, String packProblem,
                        boolean packEnabled, boolean biome, boolean structure, String worldFolder) {}

    public WorldgenReport {
        lines = List.copyOf(lines);
    }

    public static WorldgenReport of(Facts facts) {
        var lines = new ArrayList<Line>();
        var server = "Server: " + facts.brand() + " " + facts.version() + " build " + facts.build();
        if (!EmbeddedPack.MINECRAFT_VERSION.equals(facts.version())) {
            lines.add(new Line(Result.PROBLEM, server + " (only " + EmbeddedPack.MINECRAFT_VERSION + " is supported)"));
        } else if (!facts.paper()) {
            lines.add(new Line(Result.WARNING, server + " (only made for Paper, not tested on this server)"));
        } else {
            lines.add(new Line(Result.OK, server));
        }

        if (facts.packName() == null) {
            lines.add(new Line(Result.PROBLEM, "Datapack: not found, because " + facts.packProblem()));
            // Everything else would only repeat the same problem.
            return new WorldgenReport(lines);
        }
        lines.add(new Line(Result.OK, "Datapack found: " + facts.packName()));
        lines.add(facts.packEnabled()
                ? new Line(Result.OK, "Datapack enabled")
                : new Line(Result.PROBLEM, "Datapack disabled: run /datapack enable \"" + facts.packName()
                        + "\" and restart the server"));
        lines.add(registered("Biome", WorldgenKeys.BIOME.asString(), facts.biome()));
        lines.add(registered("Structure", WorldgenKeys.STRUCTURE.asString(), facts.structure()));
        lines.add(facts.worldFolder() != null
                ? new Line(Result.OK, "World " + WorldgenKeys.WORLD.asString() + " loaded: folder " + facts.worldFolder())
                : new Line(Result.PROBLEM, "World " + WorldgenKeys.WORLD.asString() + " not loaded: restart the server"));
        return new WorldgenReport(lines);
    }

    private static Line registered(String kind, String key, boolean registered) {
        return registered
                ? new Line(Result.OK, kind + " registered: " + key)
                : new Line(Result.PROBLEM, kind + " not registered: " + key + " (restart the server, /reload is not enough)");
    }

    public boolean healthy() {
        return lines.stream().noneMatch(line -> line.result() == Result.PROBLEM);
    }
}
