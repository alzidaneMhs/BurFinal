package io.github.azenenen.burfinal.sim;

import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryHolder;
import org.mockbukkit.mockbukkit.inventory.InventoryMock;

/** An inventory that can say whose it is without a copy of the block. */
public final class Case extends InventoryMock {

    public Case(InventoryHolder holder, int size, InventoryType type) {
        super(holder, size, type);
    }

    @Override
    public InventoryHolder getHolder(boolean snapshot) {
        return getHolder();
    }
}
