package io.github.azenenen.burfinal.model;

import io.github.azenenen.burfinal.boss.Boss;
import io.github.azenenen.burfinal.boss.BossDefinition.VisualMode;
import io.github.azenenen.burfinal.config.Content;
import io.github.azenenen.burfinal.entity.EntityFactory;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.plugin.Plugin;

/** Puts models on bosses, and decides who sees which parts. If something is wrong, the boss simply looks like its creature. */
public final class Models implements Listener {

    /** Somebody with the resource pack who is not further away than this decides how a boss looks. */
    private static final double NEAR = 128;

    private final Plugin plugin;
    private final Supplier<Content> content;
    private final ResourcePacks packs;
    private final Set<ModelInstance> active = new LinkedHashSet<>();
    private final Set<String> refused = new HashSet<>();

    public Models(Plugin plugin, Supplier<Content> content, ResourcePacks packs) {
        this.plugin = plugin;
        this.content = content;
        this.packs = packs;
    }

    /** @return {@code null} if the boss has no model or it cannot be shown */
    public ModelInstance attach(Boss boss) {
        var visual = boss.definition().visual();
        var dressed = withPack(boss);
        if (dressed == null && visual.mode() == VisualMode.VANILLA) {
            return null;
        }
        var model = dressed != null ? dressed : content.get().models().get(visual.model());
        var limits = content.get().settings().limits();
        if (model == null) {
            return without(boss, "the model " + visual.model() + " does not exist");
        }
        if (model.displays() > limits.modelParts()) {
            return without(boss, "it needs " + model.displays() + " parts and only " + limits.modelParts() + " are allowed");
        }
        var world = boss.entity().getWorld();
        if (full(world)) {
            return without(boss, "there are already " + limits.modelsPerWorld() + " models in " + world.getName());
        }
        var shown = new ArrayList<ModelInstance.Shown>();
        try {
            for (var part : model.parts()) {
                if (part.itemModel() != null) {
                    shown.add(display(boss, model, part, true));
                }
                if (part.item() != null) {
                    shown.add(display(boss, model, part, false));
                }
            }
        } catch (RuntimeException exception) {
            shown.forEach(one -> one.display().remove());
            boss.entity().setInvisible(false);
            refused.add(model.id());
            plugin.getSLF4JLogger().warn("The model of {} could not be created, so it looks like its creature.", boss.definition().id(), exception);
            return null;
        }
        if (dressed != null) {
            EntityFactory.disguise(boss.entity(), boss.definition().entity());
        } else if (visual.mode() == VisualMode.RESOURCE_PACK_MODEL) {
            boss.entity().setInvisible(true);
        }
        var instance = new ModelInstance[1];
        instance[0] = new ModelInstance(model, boss.entity(), List.copyOf(shown), () -> active.remove(instance[0]));
        active.add(instance[0]);
        for (var player : world.getPlayers()) {
            show(player, instance[0]);
        }
        return instance[0];
    }

    /** Whether a boss should be created anew, because somebody has come who can see the model of the resource pack. */
    public boolean better(Boss boss, ModelInstance now) {
        var dressed = withPack(boss);
        return dressed != null && (now == null ? !full(boss.entity().getWorld()) : !now.definition().id().equals(dressed.id()));
    }

    /**
     * The model of the resource pack, if somebody near the boss can see it. Nobody else has to: they see its parts as blocks. Without anybody like that
     * the boss keeps the look that it has without the pack, which is the better one of the two.
     */
    private ModelDefinition withPack(Boss boss) {
        var id = boss.definition().visual().withPack();
        var model = id == null || refused.contains(id) ? null : content.get().models().get(id);
        if (model == null) {
            return null;
        }
        var place = boss.location();
        if (place.getWorld().getPlayers().stream().noneMatch(player -> player.getLocation().distanceSquared(place) <= NEAR * NEAR
                && packs.has(player, model.pack(), model.version()))) {
            return null;
        }
        if (model.displays() > content.get().settings().limits().modelParts()) {
            refused.add(id);
            plugin.getSLF4JLogger().warn("The model {} is not used, because it needs {} parts and only {} are allowed.", id, model.displays(),
                    content.get().settings().limits().modelParts());
            return null;
        }
        return model;
    }

    private boolean full(World world) {
        return active.stream().filter(one -> one.displays().getFirst().getWorld().equals(world)).count() >= content.get().settings().limits().modelsPerWorld();
    }

    private ModelInstance without(Boss boss, String reason) {
        plugin.getSLF4JLogger().warn("{} looks like its creature, because {}.", boss.definition().id(), reason);
        return null;
    }

    private ModelInstance.Shown display(Boss boss, ModelDefinition model, ModelDefinition.Part part, boolean custom) {
        var place = boss.location();
        place.setPitch(0);
        var display = place.getWorld().spawn(new Location(place.getWorld(), place.getX(), place.getY(), place.getZ(), place.getYaw(), 0), ItemDisplay.class, created -> {
            created.setPersistent(false);
            created.setItemStack(item(part, custom));
            // Any other kind would change the size: blocks in an item frame, for example, are only half as large.
            created.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            created.setViewRange((float) model.range());
            created.setTeleportDuration(2);
            created.setGlowing(part.glowing());
            if (part.light() >= 0) {
                created.setBrightness(new Display.Brightness(part.light(), part.light()));
            }
            // Parts that belong to one kind of player are hidden first and then shown to them.
            created.setVisibleByDefault(part.itemModel() == null);
        });
        boss.encounter().own(display);
        boss.entity().addPassenger(display);
        return new ModelInstance.Shown(part, display, custom);
    }

    private static ItemStack item(ModelDefinition.Part part, boolean custom) {
        var item = ItemStack.of(part.item() == null ? org.bukkit.Material.PAPER : part.item());
        item.editMeta(meta -> {
            if (custom) {
                meta.setItemModel(part.itemModel());
            }
            if (part.color() != null) {
                if (meta instanceof LeatherArmorMeta leather) {
                    leather.setColor(part.color());
                } else {
                    var data = meta.getCustomModelDataComponent();
                    data.setColors(List.of(part.color()));
                    meta.setCustomModelDataComponent(data);
                }
            }
            if (part.enchanted()) {
                meta.setEnchantmentGlintOverride(true);
            }
        });
        return item;
    }

    private void show(Player player, ModelInstance instance) {
        var has = packs.has(player, instance.definition().pack(), instance.definition().version());
        for (var one : instance.parts()) {
            if (one.part().itemModel() == null) {
                continue;
            }
            if (one.custom() == has) {
                player.showEntity(plugin, one.display());
            } else {
                player.hideEntity(plugin, one.display());
            }
        }
    }

    /** Whoever comes later has to be told as well: parts that are only for some players are hidden from everybody else. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        refresh(event.getPlayer());
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent event) {
        refresh(event.getPlayer());
    }

    /** Call this when the state of the resource packs of a player changes. */
    public void refresh(Player player) {
        for (var instance : active) {
            if (instance.displays().getFirst().getWorld().equals(player.getWorld())) {
                show(player, instance);
            }
        }
    }

    public int active() {
        return active.size();
    }

    public void removeAll() {
        List.copyOf(active).forEach(ModelInstance::remove);
    }

    /** After the files were read again, a model that could not be used before may be fine. */
    public void reload() {
        refused.clear();
    }
}
