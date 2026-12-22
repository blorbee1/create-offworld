package com.blorbee.pneumatics.content.tank;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.api.storage.GasTank;
import com.blorbee.pneumatics.api.storage.IGasHandler;

import java.util.Objects;

final class CreativeGasSupply implements IGasHandler {
    private final GasTank sample;

    CreativeGasSupply(GasTank sample) {
        this.sample = sample;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public GasStack getGasInTank(int tank) {
        return sample.getGasInTank(tank);
    }

    @Override
    public int getTankCapacity(int tank) {
        return sample.getTankCapacity(tank);
    }

    @Override
    public boolean isGasValid(int tank, GasStack stack) {
        Objects.checkIndex(tank, 1);
        return false;
    }

    @Override
    public int fill(GasStack resource, Action action) {
        return 0;
    }

    @Override
    public GasStack drain(GasStack requested, Action action) {
        return sample.drain(requested, Action.SIMULATE);
    }

    @Override
    public GasStack drain(int maxDrain, Action action) {
        return sample.drain(maxDrain, Action.SIMULATE);
    }
}
