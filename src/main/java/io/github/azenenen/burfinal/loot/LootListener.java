package io.github.azenenen.burfinal.loot;

import io.github.azenenen.burfinal.structure.Site;
import io.github.azenenen.burfinal.structure.Sites;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.EquipmentSlot;

/** Connects chests of structures with {@link LootService} and protects them. */
public final class LootListener implements Listener {

    public static final String BREAK = "burfinal.admin.loot.break";

    private final LootService loot;
    private final Sites sites;
    private final LootService.Gate gate;

    public LootListener(LootService loot, Sites sites, LootService.Gate gate) {
        this.loot = loot;
        this.sites = sites;
        this.gate = gate;
    }

    private Site site(Block block) {
        return sites.in(block.getChunk()).stream().filter(site -> site.contains(block.getLocation(), 0)).findFirst().orElse(null);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onOpen(PlayerInteractEvent event) {
        var block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || event.useInteractedBlock() == org.bukkit.event.Event.Result.DENY) {
            return;
        }
        var profile = LootService.profileOf(block);
        if (profile.isEmpty()) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND || event.getPlayer().getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        var site = site(block);
        var closed = site == null ? java.util.Optional.<net.kyori.adventure.text.Component>empty() : gate.closed(event.getPlayer(), site);
        if (closed.isPresent()) {
            event.getPlayer().sendActionBar(closed.get());
            return;
        }
        loot.open(event.getPlayer(), block, site, profile.get());
    }

    /** The loot tables in the templates are only for the time without this plugin. */
    @EventHandler
    public void onGenerate(LootGenerateEvent event) {
        var key = event.getLootTable().getKey();
        if (key.getNamespace().equals("burfinal") && key.getKey().startsWith("managed/")) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (LootService.profileOf(event.getBlock()).isPresent()) {
            var player = event.getPlayer();
            if (player.getGameMode() != GameMode.CREATIVE || !player.hasPermission(BREAK)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> LootService.profileOf(block).isPresent());
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> LootService.profileOf(block).isPresent());
    }

    @EventHandler(ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        if (LootService.profileOf(event.getBlock()).isPresent()) {
            event.setCancelled(true);
        }
    }

    /** Hoppers would empty the block without anybody seeing it, or fill it with what nobody can take out. */
    @EventHandler(ignoreCancelled = true)
    public void onMove(InventoryMoveItemEvent event) {
        if (managed(event.getSource().getHolder(false)) || managed(event.getDestination().getHolder(false))) {
            event.setCancelled(true);
        }
    }

    private static boolean managed(Object holder) {
        if (holder instanceof DoubleChest chest) {
            return managed(chest.getLeftSide()) || managed(chest.getRightSide());
        }
        return holder instanceof BlockState state && state.isPlaced() && LootService.profileOf(state.getBlock()).isPresent();
    }

    /** Only taking out is possible. Otherwise somebody would use it as storage and lose everything at the next reset. */
    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof LootService.Open shown)) {
            return;
        }
        var top = event.getClickedInventory() == event.getView().getTopInventory();
        var action = event.getAction();
        var allowed = top ? switch (action) {
            case PICKUP_ALL, PICKUP_HALF, PICKUP_ONE, PICKUP_SOME, MOVE_TO_OTHER_INVENTORY, DROP_ALL_SLOT, DROP_ONE_SLOT, NOTHING, CLONE_STACK -> true;
            // With an empty slot in the bar, the number keys only take something out.
            case HOTBAR_SWAP -> empty(event);
            default -> false;
        } : action != InventoryAction.MOVE_TO_OTHER_INVENTORY;
        if (!allowed) {
            event.setCancelled(true);
        } else {
            loot.changed(shown);
        }
    }

    private static boolean empty(InventoryClickEvent event) {
        var inventory = event.getWhoClicked().getInventory();
        var item = event.getHotbarButton() < 0 ? inventory.getItemInOffHand() : inventory.getItem(event.getHotbarButton());
        return item == null || item.isEmpty();
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof LootService.Open
                && event.getRawSlots().stream().anyMatch(slot -> slot < event.getView().getTopInventory().getSize())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder(false) instanceof LootService.Open shown && event.getPlayer() instanceof Player player) {
            loot.closed(shown, player);
        }
    }
}
