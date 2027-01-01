package io.github.azenenen.burfinal.sim;

import java.lang.invoke.MethodHandles;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.dynamic.scaffold.subclass.ConstructorStrategy;
import net.bytebuddy.implementation.MethodDelegation;
import net.bytebuddy.implementation.bind.annotation.Argument;
import net.bytebuddy.implementation.bind.annotation.This;
import net.bytebuddy.matcher.ElementMatchers;
import org.bukkit.Axis;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.structure.StructureRotation;

/** Blocks that can be turned with a building, which MockBukkit does not know. */
public final class Turned {

    private static final List<BlockFace> AROUND = List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);
    private static final Map<Class<?>, Class<?>> TYPES = new ConcurrentHashMap<>();

    private Turned() {}

    public static final class Rotation {
        private Rotation() {}

        public static void rotate(@This Object block, @Argument(0) StructureRotation rotation) {
            var steps = switch (rotation) {
                case NONE -> 0;
                case CLOCKWISE_90 -> 1;
                case CLOCKWISE_180 -> 2;
                case COUNTERCLOCKWISE_90 -> 3;
            };
            if (block instanceof Directional directional && AROUND.contains(directional.getFacing())) {
                directional.setFacing(AROUND.get((AROUND.indexOf(directional.getFacing()) + steps) % 4));
            } else if (block instanceof Orientable orientable && steps % 2 == 1 && orientable.getAxis() != Axis.Y) {
                orientable.setAxis(orientable.getAxis() == Axis.X ? Axis.Z : Axis.X);
            }
        }
    }

    static BlockData of(BlockData block) {
        var original = block.getClass();
        try {
            var type = TYPES.computeIfAbsent(original, Turned::subclass);
            var constructor = java.util.Arrays.stream(type.getDeclaredConstructors()).filter(one -> one.getParameterCount() == 1 && one.getParameterTypes()[0].isAssignableFrom(original)).findFirst();
            if (constructor.isEmpty()) {
                return block;
            }
            constructor.get().setAccessible(true);
            return (BlockData) constructor.get().newInstance(block);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(original.getSimpleName(), exception);
        }
    }

    private static Class<?> subclass(Class<?> original) {
        try {
            return new ByteBuddy().subclass(original, ConstructorStrategy.Default.IMITATE_SUPER_CLASS).method(ElementMatchers.named("rotate")).intercept(MethodDelegation.to(Rotation.class)).make()
                    .load(original.getClassLoader(), ClassLoadingStrategy.UsingLookup.of(MethodHandles.privateLookupIn(original, MethodHandles.lookup()))).getLoaded();
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
