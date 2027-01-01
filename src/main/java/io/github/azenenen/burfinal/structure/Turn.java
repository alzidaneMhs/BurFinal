package io.github.azenenen.burfinal.structure;

import org.bukkit.block.structure.StructureRotation;

/**
 * How a building was turned, clockwise when seen from above. The tools for the world generation use the same numbers, and
 * compared them with what Minecraft does.
 */
public enum Turn {
    NONE(StructureRotation.NONE), RIGHT(StructureRotation.CLOCKWISE_90), BACK(StructureRotation.CLOCKWISE_180),
    LEFT(StructureRotation.COUNTERCLOCKWISE_90);

    private final StructureRotation rotation;

    Turn(StructureRotation rotation) {
        this.rotation = rotation;
    }

    public StructureRotation rotation() {
        return rotation;
    }

    /** Whether width and length are swapped. */
    public boolean sideways() {
        return this == RIGHT || this == LEFT;
    }

    /** The x of a block in the turned building, whose size was {@code wide} times {@code deep} before. */
    public int x(int x, int z, int wide, int deep) {
        return switch (this) {
            case NONE -> x;
            case RIGHT -> deep - 1 - z;
            case BACK -> wide - 1 - x;
            case LEFT -> z;
        };
    }

    public int z(int x, int z, int wide, int deep) {
        return switch (this) {
            case NONE -> z;
            case RIGHT -> x;
            case BACK -> deep - 1 - z;
            case LEFT -> wide - 1 - x;
        };
    }
}
