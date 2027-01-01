package io.github.azenenen.burfinal.sim;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import net.bytebuddy.ByteBuddy;
import net.bytebuddy.dynamic.loading.ClassLoadingStrategy;
import net.bytebuddy.dynamic.scaffold.subclass.ConstructorStrategy;
import net.bytebuddy.implementation.MethodDelegation;
import net.bytebuddy.implementation.bind.annotation.AllArguments;
import net.bytebuddy.implementation.bind.annotation.Origin;
import net.bytebuddy.implementation.bind.annotation.RuntimeType;
import net.bytebuddy.implementation.bind.annotation.SuperCall;
import net.bytebuddy.implementation.bind.annotation.This;
import net.bytebuddy.matcher.ElementMatchers;
import org.bukkit.inventory.EquipmentSlot;
import org.mockbukkit.mockbukkit.entity.LivingEntityMock;
import org.mockbukkit.mockbukkit.exception.UnimplementedOperationException;

/**
 * MockBukkit throws an exception for everything that it does not simulate. In here such a method does nothing instead, and is
 * written down, so that a test still can go through a whole fight.
 */
public final class Lenient {

    /** What was called although it is not simulated. */
    public static final Set<String> SKIPPED = ConcurrentHashMap.newKeySet();

    private static final Map<Class<?>, Class<?>> TYPES = new ConcurrentHashMap<>();

    private Lenient() {}

    public static final class Calls {
        private Calls() {}

        @RuntimeType
        public static Object call(@SuperCall Callable<?> real, @Origin Method method, @This Object self, @AllArguments Object[] values) throws Exception {
            if (self instanceof LivingEntityMock living && method.getName().equals("damage")) {
                Hits.hit(living, (double) values[0], values.length > 1 ? values[1] : null);
                return null;
            }
            if (method.getName().equals("hasLineOfSight")) {
                return true;
            }
            if (method.getName().equals("canUseEquipmentSlot")) {
                // Everything that looks like a human can wear armor.
                return values[0] != EquipmentSlot.BODY && values[0] != EquipmentSlot.SADDLE;
            }
            if (method.getName().equals("getAttackCooldown")) {
                // Every blow in the tests is a full one.
                return 1f;
            }
            try {
                return real.call();
            } catch (UnimplementedOperationException exception) {
                SKIPPED.add(method.getDeclaringClass().getSimpleName() + "." + method.getName());
                return nothing(method.getReturnType());
            }
        }
    }

    static Object nothing(Class<?> type) {
        if (type == boolean.class) {
            return false;
        } else if (type == int.class) {
            return 0;
        } else if (type == long.class) {
            return 0L;
        } else if (type == float.class) {
            return 0f;
        } else if (type == double.class) {
            return 0.0;
        } else if (type == Set.class) {
            return Set.of();
        } else if (type == List.class || type == Collection.class) {
            return List.of();
        } else if (type.isInterface() && type != void.class) {
            // For example the goals of a creature: something that accepts everything.
            return Proxy.newProxyInstance(Lenient.class.getClassLoader(), new Class<?>[] {type}, (self, method, values) -> switch (method.getName()) {
                case "equals" -> self == values[0];
                case "hashCode" -> System.identityHashCode(self);
                case "toString" -> "nothing";
                default -> nothing(method.getReturnType());
            });
        }
        return null;
    }

    private static MethodHandles.Lookup lookup(Class<?> type) {
        try {
            return MethodHandles.privateLookupIn(type, MethodHandles.lookup());
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T create(Class<T> type, Class<?>[] signature, Object... values) {
        var lenient = (Class<? extends T>) TYPES.computeIfAbsent(type, original -> new ByteBuddy().subclass(original, ConstructorStrategy.Default.IMITATE_SUPER_CLASS_OPENING)
                .method(ElementMatchers.isPublic().and(ElementMatchers.not(ElementMatchers.isAbstract())).and(ElementMatchers.not(ElementMatchers.isDeclaredBy(Object.class))))
                .intercept(MethodDelegation.to(Calls.class)).make().load(original.getClassLoader(), ClassLoadingStrategy.UsingLookup.of(lookup(original))).getLoaded());
        try {
            var constructor = lenient.getDeclaredConstructor(signature);
            constructor.setAccessible(true);
            return constructor.newInstance(values);
        } catch (InvocationTargetException exception) {
            throw new IllegalStateException(type.getSimpleName(), exception.getCause());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(type.getSimpleName(), exception);
        }
    }
}
