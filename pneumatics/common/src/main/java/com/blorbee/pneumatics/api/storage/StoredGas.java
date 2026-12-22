package com.blorbee.pneumatics.api.storage;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.component.DataComponentType;

import java.util.Objects;

public class StoredGas {
    public static Codec<StoredGas> codec(int capacity) {
        return GasStack.CODEC.validate(stack ->
            canStore(stack) && stack.getAmount() <= capacity ? DataResult.success(stack)
                : DataResult.error(() -> "Expected 1 to " + capacity + " mB of persistent gas"))
            .xmap(StoredGas::new, contents -> contents.gas);
    }

    private final GasStack gas;

    private StoredGas(GasStack gas) {
        this.gas = gas.copy();
    }

    public static boolean canStore(GasStack gas) {
        return !gas.isEmpty() && gas.getComponents().keySet().stream().noneMatch(DataComponentType::isTransient);
    }

    public static StoredGas of(GasStack gas, int capacity) {
        if (!canStore(gas) || gas.getAmount() > capacity)
            throw new IllegalArgumentException("Invalid stored gas");
        return new StoredGas(gas);
    }

    public GasStack gas() {
        return gas.copy();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof StoredGas contents && GasStack.matches(gas, contents.gas);
    }

    @Override
    public int hashCode() {
        return Objects.hash(gas.getId(), gas.getAmount(), gas.getComponents());
    }
}
