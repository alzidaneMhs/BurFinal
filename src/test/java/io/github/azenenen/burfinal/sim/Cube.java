package io.github.azenenen.burfinal.sim;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.util.BoundingBox;
import org.mockbukkit.mockbukkit.block.BlockMock;

/** A block that is either air or a full cube. */
public class Cube extends BlockMock {

    public Cube(Material type, Location at) {
        super(type, at);
    }

    /** MockBukkit would keep what was stored in the block before. */
    @Override
    public void setBlockData(BlockData data) {
        if (data.getMaterial() != getType()) {
            setType(data.getMaterial(), false);
        }
        super.setBlockData(data);
    }

    @Override
    public void setBlockData(BlockData data, boolean physics) {
        setBlockData(data);
    }

    @Override
    public boolean isPassable() {
        return !getType().isSolid();
    }

    @Override
    public boolean isCollidable() {
        return getType().isSolid();
    }

    @Override
    public BoundingBox getBoundingBox() {
        return isPassable() ? new BoundingBox() : new BoundingBox(getX(), getY(), getZ(), getX() + 1, getY() + 1, getZ() + 1);
    }
}
