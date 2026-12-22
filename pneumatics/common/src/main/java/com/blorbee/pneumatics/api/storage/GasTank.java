package com.blorbee.pneumatics.api.storage;

import com.blorbee.pneumatics.api.gas.GasStack;

import java.util.Objects;
import java.util.function.Predicate;

public final class GasTank implements IGasHandler {
    private final int capacity;
    private final Predicate<GasStack> validator;
    private final Runnable onChanged;
    private GasStack contents = GasStack.EMPTY;

    public GasTank(int capacity) {
        this(capacity, stack -> true, () -> {});
    }

    public GasTank(int capacity, Predicate<GasStack> validator, Runnable onChanged) {
        if (capacity <= 0)
            throw new IllegalArgumentException("Gas tank capacity must be positive");

        this.capacity = capacity;
        this.validator = Objects.requireNonNull(validator);
        this.onChanged = Objects.requireNonNull(onChanged);
    }

    public void load(GasStack stack) {
        if (!stack.isEmpty() && !isGasValid(0, stack))
            throw new IllegalArgumentException("Invalid tank contents");
        contents = stack.copy();
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public GasStack getGasInTank(int tank) {
        Objects.checkIndex(tank, getTanks());
        return contents.copy();
    }

    @Override
    public int getTankCapacity(int tank) {
        Objects.checkIndex(tank, getTanks());
        return capacity;
    }

    @Override
    public boolean isGasValid(int tank, GasStack stack) {
        Objects.checkIndex(tank, getTanks());
        return !stack.isEmpty() && validator.test(stack.copy());
    }

    @Override
    public int fill(GasStack resource, Action action) {
        int accepted = Math.min(resource.getAmount(), capacity - contents.getAmount());
        if (accepted <= 0 || !isGasValid(0, resource))
            return 0;

        GasStack incoming = resource.copyWithAmount(accepted);
        GasStack result = contents.isEmpty() ? incoming : GasStack.merge(contents, incoming).orElse(GasStack.EMPTY);
        if (result.isEmpty())
            return 0;

        if (action == Action.EXECUTE) {
            contents = result;
            onChanged.run();
        }
        return accepted;
    }

    @Override
    public GasStack drain(GasStack requested, Action action) {
        if (!GasStack.isSameGasSameComponents(contents, requested))
            return GasStack.EMPTY;
        return drain(requested.getAmount(), action);
    }

    @Override
    public GasStack drain(int maxDrain, Action action) {
        if (maxDrain <= 0 || contents.isEmpty())
            return GasStack.EMPTY;

        int drained = Math.min(maxDrain, contents.getAmount());
        GasStack result = contents.copyWithAmount(drained);
        if (action == Action.EXECUTE) {
            contents.shrink(drained);
            if (contents.isEmpty())
                contents = GasStack.EMPTY;
            onChanged.run();
        }
        return result;
    }
}
