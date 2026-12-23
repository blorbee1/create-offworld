package com.blorbee.pneumatics.content.pipe;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.api.storage.IGasHandler;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.EXECUTE;
import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.SIMULATE;

public class PressurizedPumpBlockEntity extends KineticBlockEntity {
    private List<GasPipeRoute.Step> previousPath = List.of();
    private ResourceLocation flowingGas;
    private BlockPos sourcePos;
    private float progress;
    private float credit;

    public PressurizedPumpBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide)
            return;

        float rpm = Math.abs(getSpeed());
        if (rpm == 0) {
            resetFlow();
            return;
        }

        Direction facing = getBlockState().getValue(PressurizedPumpBlock.FACING);
        int range = FluidPropagator.getPumpRange();

        Set<BlockPos> visited = new HashSet<>();
        visited.add(worldPosition);

        GasPipeRoute intake = GasPipeRoute.trace(level, worldPosition, facing.getOpposite(), range, visited);
        IGasHandler source = intake.handler(level);
        GasStack sample = source == null ? GasStack.EMPTY : source.drain(1, SIMULATE);
        if (sample.isEmpty()) {
            resetFlow();
            return;
        }

        List<GasPipeRoute.Step> path = new ArrayList<>(intake.steps().reversed());
        path.add(new GasPipeRoute.Step(worldPosition, facing.getOpposite()));

        GasPipeRoute outlet = GasPipeRoute.trace(level, worldPosition, facing, range, visited);
        path.addAll(outlet.steps());

        while (outlet.endpoint() != null && level.getBlockEntity(outlet.endpoint()) instanceof PressurizedPumpBlockEntity relay) {
            Direction relayFront = relay.getBlockState().getValue(PressurizedPumpBlock.FACING);
            if (relayFront.getOpposite() != outlet.face() || relay.getSpeed() == 0)
                break;

            rpm = Math.min(rpm, Math.abs(relay.getSpeed()));
            visited.add(relay.getBlockPos());
            path.add(new GasPipeRoute.Step(relay.getBlockPos(), outlet.face()));

            outlet = GasPipeRoute.trace(level, relay.getBlockPos(), relayFront, range, visited);
            path.addAll(outlet.steps());
        }

        advanceFlow(path, intake.endpoint(), sample.getId(), rpm);
        IGasHandler target = outlet.handler(level);
        if (progress < path.size() || target == null || target == source) {
            credit = 0;
            return;
        }

        transfer(source, target, rpm);
    }

    private void advanceFlow(List<GasPipeRoute.Step> path, BlockPos source, ResourceLocation gas, float rpm) {
        if (!source.equals(sourcePos) || !gas.equals(flowingGas))
            resetFlow();

        int shared = 0;
        while (shared < path.size() && shared < previousPath.size() && path.get(shared).equals(previousPath.get(shared))) {
            shared++;
        }

        if (shared != path.size() || shared != previousPath.size())
            credit = 0;

        float blocksPerTick = Math.min(1, 1 / 16f + rpm / 128f);
        progress = Math.min(path.size(), Math.min(progress, shared) + blocksPerTick);
        previousPath = path;
        flowingGas = gas;
        sourcePos = source;
    }

    private void resetFlow() {
        previousPath = List.of();
        flowingGas = null;
        sourcePos = null;
        progress = 0;
        credit = 0;
    }

    private void transfer(IGasHandler source, IGasHandler target, float rpm) {
        credit += rpm * .25f;
        int budget = (int) credit;
        credit -= budget;

        GasStack sample = source.drain(Math.max(1, budget), SIMULATE);
        int accepted = sample.isEmpty() ? 0 : target.fill(sample, SIMULATE);
        if (accepted <= 0) {
            credit = 0;
            return;
        }

        if (budget == 0)
            return;

        GasStack moved = source.drain(sample.copyWithAmount(accepted), EXECUTE);
        if (moved.isEmpty())
            return;

        int inserted = target.fill(moved, EXECUTE);
        if (inserted < moved.getAmount())
            source.fill(moved.copyWithAmount(moved.getAmount() - inserted), EXECUTE);
    }
}
