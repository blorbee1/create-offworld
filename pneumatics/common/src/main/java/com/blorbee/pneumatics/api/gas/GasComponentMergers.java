package com.blorbee.pneumatics.api.gas;

import net.minecraft.core.component.DataComponentType;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class GasComponentMergers {
    private static final Map<DataComponentType<?>, Merger<?>> MERGERS = new ConcurrentHashMap<>();

    @FunctionalInterface
    public interface Merger<T> {
        /** an empty input means the component is missing. an empty result refuses the transfer */
        Optional<T> merge(Optional<T> left, int stored, Optional<T> right, int accepted);
    }

    public static <T> void register(DataComponentType<T> type, Merger<T> merger) {
        if (MERGERS.putIfAbsent(type, merger) != null)
            throw new IllegalStateException("Gas component merger already registered for " + type);
    }

    static Optional<GasStack> merge(GasStack left, GasStack right) {
        if (left.isEmpty() || !GasStack.isSameGas(left, right) || right.getAmount() > Integer.MAX_VALUE - left.getAmount())
            return Optional.empty();

        GasStack result = left.copyWithAmount(left.getAmount() + right.getAmount());
        var types = new HashSet<>(left.getComponents().keySet());
        types.addAll(right.getComponents().keySet());

        for (var type : types) {
            if (!apply(type, left, right, result))
                return Optional.empty();
        }

        return Optional.of(result);
    }

    @SuppressWarnings("unchecked")
    private static <T> boolean apply(DataComponentType<T> type, GasStack left, GasStack right, GasStack result) {
        Optional<T> first = Optional.ofNullable(left.get(type));
        Optional<T> second = Optional.ofNullable(right.get(type));
        Merger<T> merger = (Merger<T>) MERGERS.get(type);
        if (merger == null)
            return first.equals(second);

        Optional<T> merged = merger.merge(first, left.getAmount(), second, right.getAmount());
        merged.ifPresent(value -> result.set(type, value));
        return merged.isPresent();
    }
}
