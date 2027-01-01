package io.github.azenenen.burfinal.ai;

import java.util.List;
import java.util.function.Predicate;

/**
 * A node of a behavior tree.
 *
 * @param <C> what it decides about
 */
@FunctionalInterface
public interface Behavior<C> {

    enum Result { SUCCESS, FAILURE, RUNNING }

    Result run(C context);

    /** The first child that does not fail decides. */
    static <C> Behavior<C> first(List<Behavior<C>> children) {
        var all = List.copyOf(children);
        return context -> {
            for (var child : all) {
                var result = child.run(context);
                if (result != Result.FAILURE) {
                    return result;
                }
            }
            return Result.FAILURE;
        };
    }

    /** Runs the children in turn, until one does not succeed. */
    @SafeVarargs
    static <C> Behavior<C> all(Behavior<C>... children) {
        return context -> {
            for (var child : children) {
                var result = child.run(context);
                if (result != Result.SUCCESS) {
                    return result;
                }
            }
            return Result.SUCCESS;
        };
    }

    static <C> Behavior<C> when(Predicate<C> condition) {
        return context -> condition.test(context) ? Result.SUCCESS : Result.FAILURE;
    }

    /** Something that is done and never fails. */
    static <C> Behavior<C> act(java.util.function.Consumer<C> action) {
        return context -> {
            action.accept(context);
            return Result.SUCCESS;
        };
    }
}
