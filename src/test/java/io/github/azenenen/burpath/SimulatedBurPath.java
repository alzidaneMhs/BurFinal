package io.github.azenenen.burpath;

import io.github.azenenen.burpath.util.Platform;
import java.lang.reflect.Proxy;
import java.util.Set;
import org.bukkit.inventory.Inventory;

/**
 * The real BurPath, except for the part that asks a server for things MockBukkit does not have, such as the tags of
 * biomes. The tests of BurPath replace the same part.
 */
public class SimulatedBurPath extends BurPathPlugin {

    @Override
    protected Platform createPlatform() {
        return (Platform) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Platform.class},
                (proxy, method, arguments) -> {
                    if (method.getReturnType() == Set.class) {
                        return Set.of();
                    }
                    if (method.getReturnType() == void.class) {
                        return null;
                    }
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    if (method.getName().equals("attackCharge")) {
                        return 1f;
                    }
                    if (method.getName().equals("holder")) {
                        // The simulated players have no crafting inventory.
                        return arguments[0] == null ? null : ((Inventory) arguments[0]).getHolder();
                    }
                    throw new UnsupportedOperationException(method + " is not simulated");
                });
    }
}
