package io.github.azenenen.burfinal.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** What is known about the world generation, in the order in which things can go wrong. */
public record WorldgenReport(List<Line> lines) {

    /** Whether a line is good news. */
    public enum Result { OK, WARNING, PROBLEM }

    /** One checked thing. */
    public record Line(Result result, String text) {}

    /**
     * What the server says. Kept apart from the server so that it can be tested.
     *
     * @param worlds the folder of every world, or {@code null} for one that is not loaded
     */
    public record Facts(String brand, String version, String build, boolean paper, String packName, String packProblem, boolean packEnabled, String profile, int changes,
                        int biomes, List<String> missingBiomes, int structures, List<String> missingStructures, Map<String, String> worlds) {}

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
        lines.add(new Line(Result.OK, "Profile " + facts.profile() + (facts.changes() == 0 ? "" : ", your settings replace " + facts.changes() + " files")));
        lines.add(registered("Biomes", facts.biomes(), facts.missingBiomes()));
        lines.add(registered("Structures", facts.structures(), facts.missingStructures()));
        facts.worlds().forEach((world, folder) -> lines.add(folder != null
                ? new Line(Result.OK, "World " + world + " loaded: folder " + folder)
                : new Line(Result.PROBLEM, "World " + world + " not loaded: restart the server")));
        return new WorldgenReport(lines);
    }

    private static Line registered(String kind, int all, List<String> missing) {
        if (missing.isEmpty() && all > 0) {
            return new Line(Result.OK, kind + " registered: all " + all);
        }
        var some = String.join(", ", missing.subList(0, Math.min(5, missing.size()))) + (missing.size() > 5 ? " and " + (missing.size() - 5) + " more" : "");
        return new Line(Result.PROBLEM, kind + " not registered: " + (all == 0 ? "their list is missing in the plugin" : some) + " (restart the server, /reload is not enough)");
    }

    public boolean healthy() {
        return lines.stream().noneMatch(line -> line.result() == Result.PROBLEM);
    }
}
