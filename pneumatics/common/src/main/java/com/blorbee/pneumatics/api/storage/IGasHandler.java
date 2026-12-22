package com.blorbee.pneumatics.api.storage;

import com.blorbee.pneumatics.api.gas.GasStack;

public interface IGasHandler {
    enum Action {
        SIMULATE,
        EXECUTE
    }

    int getTanks();

    GasStack getGasInTank(int tank);

    int getTankCapacity(int tank);

    /** Tests the tank's filter independently of its current contents or free space */
    boolean isGasValid(int tank, GasStack stack);

    int fill(GasStack resource, Action action);

    GasStack drain(GasStack requested, Action action);

    GasStack drain(int maxDrain, Action action);
}
