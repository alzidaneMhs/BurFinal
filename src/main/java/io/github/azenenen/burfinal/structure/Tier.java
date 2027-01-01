package io.github.azenenen.burfinal.structure;

import net.kyori.adventure.text.format.TextColor;

/** How special something in the world is. */
public enum Tier {
    COMMON(0xC8CDD0), UNCOMMON(0x7FD28A), RARE(0x6FA8FF), EPIC(0xC58BFF), LEGENDARY(0xFFB347), MYTHIC(0xFF5D73);

    private final TextColor color;

    Tier(int color) {
        this.color = TextColor.color(color);
    }

    public TextColor color() {
        return color;
    }
}
