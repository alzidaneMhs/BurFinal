package io.github.azenenen.burfinal.api;

import java.util.List;
import net.kyori.adventure.text.Component;

/** What is known about a boss from its file. */
public record BossInfo(String id, Component name, BossCategory category, double health, List<String> phases, List<String> skills) {

    public BossInfo {
        phases = List.copyOf(phases);
        skills = List.copyOf(skills);
    }
}
