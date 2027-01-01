package io.github.azenenen.burfinal.api;

import net.kyori.adventure.text.Component;

/**
 * What is known about a structure.
 *
 * @param rarity one of COMMON, RARE, EPIC, LEGENDARY and MYTHIC
 * @param boss   the ID of the boss that belongs to it, or {@code null}
 */
public record StructureInfo(String id, Component name, String dimension, String rarity, String boss) {}
