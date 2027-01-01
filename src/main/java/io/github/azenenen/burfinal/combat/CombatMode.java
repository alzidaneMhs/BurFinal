package io.github.azenenen.burfinal.combat;

/** Who decides how a boss moves and hits. */
public enum CombatMode {
    /** Minecraft moves the creature and lets it hit. BurFinal adds skills, phases and its choice of the target. */
    VANILLA_ENHANCED,
    /** BurFinal moves the creature. It hits as in Minecraft, with the damage attribute, armor and shields. */
    HYBRID,
    /** BurFinal does everything. Blows of Minecraft are cancelled and replaced by the ones from the file. */
    FULLY_CUSTOM
}
