package com.blorbee.pneumatics.content.canister;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.api.storage.GasTank;
import com.blorbee.pneumatics.api.storage.IGasHandlerItem;
import com.blorbee.pneumatics.api.storage.StoredGas;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

import static com.blorbee.pneumatics.registry.PneumaticsDataComponents.CANISTER_CONTENTS;

public class GasCanisterHandler implements IGasHandlerItem {
    private final ItemStack container;

    public GasCanisterHandler(ItemStack container) {
        this.container = container;
    }

    @Override
    public ItemStack getContainer() {
        return container;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public GasStack getGasInTank(int tank) {
        Objects.checkIndex(tank, getTanks());
        return GasCanisterItem.contents(container);
    }

    @Override
    public int getTankCapacity(int tank) {
        Objects.checkIndex(tank, getTanks());
        return GasCanisterItem.CAPACITY;
    }

    @Override
    public boolean isGasValid(int tank, GasStack stack) {
        Objects.checkIndex(tank, getTanks());
        return container.getCount() == 1 && StoredGas.canStore(stack);
    }

    private GasTank snapshot() {
        GasTank tank = new GasTank(GasCanisterItem.CAPACITY);
        tank.fill(getGasInTank(0), Action.EXECUTE);
        return tank;
    }

    private void commit(GasTank tank) {
        GasStack remaining = tank.getGasInTank(0);
        if (remaining.isEmpty())
            container.remove(CANISTER_CONTENTS);
        else
            container.set(CANISTER_CONTENTS, StoredGas.of(remaining, GasCanisterItem.CAPACITY));
    }

    @Override
    public int fill(GasStack resource, Action action) {
        if (!isGasValid(0, resource))
            return 0;

        GasTank tank = snapshot();
        int accepted = tank.fill(resource, action);
        if (action == Action.EXECUTE && accepted > 0)
            commit(tank);

        return accepted;
    }

    @Override
    public GasStack drain(GasStack requested, Action action) {
        if (!GasStack.isSameGasSameComponents(getGasInTank(0), requested))
            return GasStack.EMPTY;
        return drain(requested.getAmount(), action);
    }

    @Override
    public GasStack drain(int maxDrain, Action action) {
        if (container.getCount() != 1)
            return GasStack.EMPTY;

        GasTank tank = snapshot();
        GasStack result = tank.drain(maxDrain, action);
        if (action == Action.EXECUTE && !result.isEmpty())
            commit(tank);

        return result;
    }
}
