package io.github.azenenen.burfinal.item;

import java.util.Arrays;
import org.bukkit.block.Crafter;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.BrewingStandFuelEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/** Items of BurFinal look like ones of Minecraft, but must not be used as such: a star fragment is no nether star for a beacon. */
public final class ItemGuard implements Listener {

    private static boolean custom(ItemStack item) {
        return Items.idOf(item).isPresent();
    }

    private static boolean anyCustom(ItemStack[] items) {
        return Arrays.stream(items).anyMatch(ItemGuard::custom);
    }

    @EventHandler
    public void onPrepare(PrepareItemCraftEvent event) {
        if (anyCustom(event.getInventory().getMatrix())) {
            event.getInventory().setResult(null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (event.getBlock().getState(false) instanceof Crafter crafter && anyCustom(crafter.getInventory().getContents())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSmith(PrepareSmithingEvent event) {
        if (anyCustom(event.getInventory().getContents())) {
            event.setResult(null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEnchant(PrepareItemEnchantEvent event) {
        if (custom(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBrew(BrewEvent event) {
        if (custom(event.getContents().getIngredient())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBrewingFuel(BrewingStandFuelEvent event) {
        if (custom(event.getFuel())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (custom(event.getItemInHand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (custom(event.getItem())) {
            event.setCancelled(true);
        }
    }

    /** Throwing or lighting something. The block that is clicked still works, because altars are touched like this. */
    @EventHandler(priority = EventPriority.LOW)
    public void onUse(PlayerInteractEvent event) {
        if ((event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) && custom(event.getItem())) {
            event.setUseItemInHand(Event.Result.DENY);
        }
    }
}
