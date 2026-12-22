package com.blorbee.pneumatics.content.canister;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.component.DataComponentType;

import java.util.Objects;

public final class CanisterContents {
    public static final int CAPACITY = 1000;

    public static final Codec<CanisterContents> CODEC = GasStack.CODEC.validate(stack ->
        canStore(stack) && stack.getAmount() <= CAPACITY ? DataResult.success(stack)
            : DataResult.error(() -> "Expected 1 to " + CAPACITY + " mB of persistent gas"))
        .xmap(CanisterContents::new, contents -> contents.gas);

    private final GasStack gas;

    private CanisterContents(GasStack gas) {
        this.gas = gas.copy();
    }

    static boolean canStore(GasStack gas) {
        return !gas.isEmpty() && gas.getComponents().keySet().stream().noneMatch(DataComponentType::isTransient);
    }

    static CanisterContents of(GasStack gas) {
        if (!canStore(gas) || gas.getAmount() > CAPACITY)
            throw new IllegalArgumentException("Invalid canister contents");
        return new CanisterContents(gas);
    }

    public GasStack gas() {
        return gas.copy();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CanisterContents contents && GasStack.matches(gas, contents.gas);
    }

    @Override
    public int hashCode() {
        return Objects.hash(gas.getId(), gas.getAmount(), gas.getComponents());
    }
}
