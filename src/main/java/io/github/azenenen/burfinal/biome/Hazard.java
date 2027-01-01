package io.github.azenenen.burfinal.biome;

import io.github.azenenen.burfinal.config.Node;
import io.papermc.paper.registry.RegistryKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * A danger of a biome. It warns first, starts after a while, and there is always something that helps against it.
 *
 * @param grace  ticks between the warning and the first effect
 * @param every  ticks between two effects
 * @param strike whether a harmless flash of lightning belongs to the damage
 */
public record Hazard(String id, When when, int grace, int every, Component warning, List<PotionEffect> effects, double damage, int freeze,
                     boolean strike, Particle particle, Protection protection) {

    /** What helps. One of these is enough, except for the armor, of which every piece is needed. */
    public record Protection(Set<PotionEffectType> effects, Set<Material> armor, Set<Material> held, Set<Material> near, int distance,
                             List<String> withoutArmor, boolean water, boolean roof, boolean sneaking) {

        static Protection read(Node node) {
            var effects = node.each("effects", name -> effect(name), "a known effect");
            var protection = new Protection(effects, node.each("armor", Material::matchMaterial, "an item of Minecraft"),
                    node.each("held", Material::matchMaterial, "an item of Minecraft"), node.each("near", Material::matchMaterial, "a block of Minecraft"),
                    node.whole("near-distance", 4, 1, 6), node.texts("without-armor"), node.flag("water", false), node.flag("roof", false), node.flag("sneaking", false));
            node.reportUnknown();
            return protection;
        }

        private static PotionEffectType effect(String name) {
            var key = org.bukkit.NamespacedKey.fromString(name);
            return key == null ? null : io.papermc.paper.registry.RegistryAccess.registryAccess().getRegistry(RegistryKey.MOB_EFFECT).get(key);
        }

        public boolean covers(Player player) {
            if (sneaking && player.isSneaking() || water && player.isInWater()
                    || roof && !When.underSky(player.getLocation()) || effects.stream().anyMatch(player::hasPotionEffect)) {
                return true;
            }
            var inventory = player.getInventory();
            if (held.contains(inventory.getItemInMainHand().getType()) || held.contains(inventory.getItemInOffHand().getType())) {
                return true;
            }
            var worn = new ArrayList<Material>();
            for (var piece : inventory.getArmorContents()) {
                if (piece != null && !piece.isEmpty()) {
                    worn.add(piece.getType());
                }
            }
            if (!armor.isEmpty() && worn.containsAll(armor)) {
                return true;
            }
            if (!withoutArmor.isEmpty() && worn.stream().noneMatch(piece -> withoutArmor.stream().anyMatch(kind -> piece.name().startsWith(kind + "_")))) {
                return true;
            }
            return !near.isEmpty() && isNear(player);
        }

        private boolean isNear(Player player) {
            var center = player.getLocation().getBlock();
            for (int x = -distance; x <= distance; x++) {
                for (int y = -2; y <= 2; y++) {
                    for (int z = -distance; z <= distance; z++) {
                        if (near.contains(center.getRelative(x, y, z).getType())) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }
    }

    public static Hazard read(Node node) {
        var effects = new ArrayList<PotionEffect>();
        for (var effect : node.children("effects")) {
            var type = effect.registered("effect", RegistryKey.MOB_EFFECT, PotionEffectType.SLOWNESS);
            effects.add(new PotionEffect(type, effect.ticks("duration", 100), effect.whole("level", 1, 1, 10) - 1, true, false, true));
            effect.reportUnknown();
        }
        if (!node.has("warning")) {
            node.problem("warning", "is missing. Players have to know what happens and what helps");
        }
        var hazard = new Hazard(node.requiredText("id"), When.read(node.child("when")), node.ticks("grace", 400), Math.max(20, node.ticks("every", 200)),
                node.message("warning", ""), List.copyOf(effects), node.number("damage", 0, 0, 20), node.whole("freeze", 0, 0, 1_000),
                node.flag("strike", false), node.particle("particle", null), Protection.read(node.child("protection")));
        node.reportUnknown();
        return hazard;
    }
}
