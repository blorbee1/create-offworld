package com.blorbee.pneumatics.content.tank;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.api.storage.GasTank;
import com.blorbee.pneumatics.api.storage.IGasHandler;
import com.blorbee.pneumatics.api.storage.StoredGas;
import com.blorbee.pneumatics.data.GasTooltip;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class PressurizedTankBlockEntity extends SyncedBlockEntity implements IHaveGoggleInformation {
    public static final int MAX_PRESSURE = 256;

    private final GasTank storage = new GasTank(FluidTankBlockEntity.getCapacityMultiplier(), StoredGas::canStore, this::contentsChanged);
    private final boolean creative;
    private int gasColor;
    private final IGasHandler handler;

    public PressurizedTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        creative = ((PressurizedTankBlock) state.getBlock()).isCreative();
        handler = creative ? new CreativeGasSupply(storage) : storage;
    }

    public IGasHandler getGasHandler() {
        return handler;
    }

    public int getGasColor() {
        return gasColor;
    }

    private void contentsChanged() {
        updateColor(storage.getGasInTank(0));
        notifyUpdate();
    }

    private void updateColor(GasStack gas) {
        gasColor = gas.isEmpty() ? 0 : 0xFF000000 | gas.getGasHolder().value().color();
    }

    void select(GasStack gas) {
        if (!creative || level == null || level.isClientSide || !StoredGas.canStore(gas))
            return;

        storage.load(gas.copyWithAmount(storage.getTankCapacity(0)));
        contentsChanged();
    }

    public double getPressure() {
        double fraction = (double) storage.getGasInTank(0).getAmount() / storage.getTankCapacity(0);
        return MAX_PRESSURE * Math.min(1, fraction);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (creative)
            return false;

        GasTooltip.goggles(storage.getGasInTank(0), storage.getTankCapacity(0), (line, indent) -> line.forGoggles(tooltip, indent));
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);

        GasStack gas = storage.getGasInTank(0);
        if (!gas.isEmpty())
            tag.put("Gas", GasStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), gas).getOrThrow());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        GasStack gas = tag.contains("Gas")
            ? GasStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("Gas")).getOrThrow()
            : GasStack.EMPTY;

        if (creative && !gas.isEmpty())
            gas = gas.copyWithAmount(storage.getTankCapacity(0));

        storage.load(gas);
        updateColor(gas);
    }
}
