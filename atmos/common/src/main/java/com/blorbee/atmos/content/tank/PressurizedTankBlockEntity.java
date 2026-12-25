package com.blorbee.atmos.content.tank;

import com.blorbee.atmos.api.gas.GasStack;
import com.blorbee.atmos.api.storage.GasTank;
import com.blorbee.atmos.api.storage.IGasHandler;
import com.blorbee.atmos.api.storage.StoredGas;
import com.blorbee.atmos.data.GasTooltip;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class PressurizedTankBlockEntity extends SyncedBlockEntity implements IHaveGoggleInformation {
    public static final int MAX_PRESSURE = 256;

    private GasTank storage = new GasTank(FluidTankBlockEntity.getCapacityMultiplier(), StoredGas::canStore, this::contentsChanged);
    private final boolean creative;
    private int gasColor;
    private float gasFill;
    private IGasHandler handler;
    private List<PressurizedTankBlockEntity> members = List.of(this);
    private int index;
    private BlockPos syncedController;

    public PressurizedTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        creative = ((PressurizedTankBlock) state.getBlock()).isCreative();
        handler = creative ? new CreativeGasSupply(storage) : storage;
    }

    public BlockPos getController() {
        return syncedController != null ? syncedController : members.getFirst().getBlockPos();
    }

    List<PressurizedTankBlockEntity> members() {
        return members;
    }

    boolean isCreativeTank() {
        return creative;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        scheduleFormation();
    }

    private void scheduleFormation() {
        if (!creative && level != null && !level.isClientSide && !isRemoved())
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    @Override
    public void onChunkUnloaded() {
        if (level != null && !level.isClientSide)
            split(false);

        super.onChunkUnloaded();
    }

    BlockPos end() {
        return members.getLast().getBlockPos();
    }

    void updateFrame() {
        updateFrame(getBlockState().getValue(PressurizedTankBlock.WINDOW));
    }

    private void updateFrame(boolean visible) {
        BlockState state = getBlockState();
        BlockPos min = getController();
        BlockPos max = end();

        for (Direction direction : Direction.values()) {
            BlockPos edge = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? max : min;
            boolean joined = worldPosition.get(direction.getAxis()) != edge.get(direction.getAxis());
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction), joined);
        }

        Direction.Axis widthAxis = PressurizedTankBlock.axis(state) == Direction.Axis.X
            ? Direction.Axis.Z : Direction.Axis.X;
        state = state.setValue(PressurizedTankBlock.WIDE, max.get(widthAxis) - min.get(widthAxis) == 2)
            .setValue(PressurizedTankBlock.WINDOW, visible);

        if (state != getBlockState())
            level.setBlock(worldPosition, state, Block.UPDATE_CLIENTS);
    }

    void connect(List<PressurizedTankBlockEntity> parts, GasStack gas) {
        int capacity = Math.multiplyExact(parts.size(), FluidTankBlockEntity.getCapacityMultiplier());
        boolean visible = parts.stream().allMatch(part -> part.getBlockState().getValue(PressurizedTankBlock.WINDOW));
        GasTank shared = new GasTank(capacity, StoredGas::canStore, parts.getFirst()::contentsChanged);
        shared.load(gas);

        for (int i = 0; i < parts.size(); i++) {
            PressurizedTankBlockEntity part = parts.get(i);
            part.members = parts;
            part.index = i;
            part.storage = shared;
            part.handler = shared;

            // single parts refresh on their tick outside chunk unloading
            if (parts.size() > 1)
                part.updateFrame(visible);

            part.invalidateCapabilities();
            part.updateColor(gas);
            part.notifyUpdate();
        }
    }

    void split(boolean removed) {
        if (members.size() == 1)
            return;

        GasStack remaining = storage.getGasInTank(0);
        int unit = FluidTankBlockEntity.getCapacityMultiplier();
        for (PressurizedTankBlockEntity part : members) {
            boolean discard = removed && part == this;
            GasStack share = discard || remaining.isEmpty() ? GasStack.EMPTY : remaining.split(Math.min(unit, remaining.getAmount()));
            part.connect(List.of(part), share);

            if (!discard)
                part.scheduleFormation();
        }
    }

    public IGasHandler getGasHandler() {
        return handler;
    }

    public int getGasColor() {
        return gasColor;
    }

    private void contentsChanged() {
        GasStack gas = storage.getGasInTank(0);

        for (PressurizedTankBlockEntity part : members) {
            part.updateColor(gas);
            part.notifyUpdate();
            if (gas.isEmpty())
                part.scheduleFormation();
        }
    }

    private void updateColor(GasStack gas) {
        gasFill = Math.min(1f, (float) gas.getAmount() / storage.getTankCapacity(0));
        gasColor = gas.isEmpty() ? 0 : 0xFF000000 | gas.getGasHolder().value().color();
    }

    void select(GasStack gas) {
        if (!creative || level == null || level.isClientSide || !StoredGas.canStore(gas))
            return;

        storage.load(gas.copyWithAmount(storage.getTankCapacity(0)));
        contentsChanged();
    }

    float getFillFraction() {
        return gasFill;
    }

    public double getPressure() {
        double fraction = (double) storage.getGasInTank(0).getAmount() / storage.getTankCapacity(0);
        return MAX_PRESSURE * Math.min(1, fraction);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (creative)
            return false;

        GasTooltip.goggles(storage.getGasInTank(0), storage.getTankCapacity(0), getPressure(), (line, indent) -> line.forGoggles(tooltip, indent));
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);

        GasStack gas = storage.getGasInTank(0);
        if (members.size() > 1 && !gas.isEmpty()) {
            int unit = FluidTankBlockEntity.getCapacityMultiplier();
            int amount = Math.clamp((long) gas.getAmount() - (long) index * unit, 0, unit);
            gas = gas.copyWithAmount(amount);
        }

        if (!gas.isEmpty())
            tag.put("Gas", GasStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), gas).getOrThrow());
    }

    @Override
    public CompoundTag writeClient(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeClient(tag, registries);
        GasStack gas = storage.getGasInTank(0);
        tag.putLong("Controller", getController().asLong());
        tag.putInt("Capacity", storage.getTankCapacity(0));

        if (!gas.isEmpty())
            tag.put("Gas", GasStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), gas).getOrThrow());

        return tag;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        GasStack gas = tag.contains("Gas")
            ? GasStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("Gas")).getOrThrow()
            : GasStack.EMPTY;

        if (tag.contains("Controller") && tag.getInt("Capacity") > 0 && (level == null || level.isClientSide)) {
            syncedController = BlockPos.of(tag.getLong("Controller"));
            storage = new GasTank(tag.getInt("Capacity"), StoredGas::canStore, this::contentsChanged);
            handler = creative ? new CreativeGasSupply(storage) : storage;
        }

        if (creative && !gas.isEmpty())
            gas = gas.copyWithAmount(storage.getTankCapacity(0));

        storage.load(gas);
        updateColor(gas);
    }
}
