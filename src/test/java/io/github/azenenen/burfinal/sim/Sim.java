package io.github.azenenen.burfinal.sim;

import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFactory;
import org.bukkit.structure.StructureManager;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.inventory.InventoryMock;


/** The simulated server. */
@SuppressWarnings("unchecked")
public class Sim extends ServerMock {

    private final ItemFactory items = new Items();

    @Override
    public ItemFactory getItemFactory() {
        // The super constructor may ask before the field is set.
        return items == null ? super.getItemFactory() : items;
    }

    @Override
    public InventoryMock createInventory(InventoryHolder holder, int size, Component title) {
        return new Case(holder, size, InventoryType.CHEST);
    }

    @Override
    public StructureManager getStructureManager() {
        return Templates.manager();
    }

    /** MockBukkit cannot turn blocks, so in the simulation everything that faces a direction is created anew. */
    @Override
    public BlockData createBlockData(String state) {
        return Turned.of(super.createBlockData(state));
    }

    @Override
    public World getWorld(NamespacedKey key) {
        return getWorlds().stream().filter(world -> world.getKey().equals(key)).findFirst().orElse(null);
    }
}
