package com.blorbee.pneumatics.content.tank;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

class TankConnectivity {
    static final int MAX_WIDTH = 3;
    static final int MAX_LENGTH = 9;

    private final Level level;
    private final BlockState state;
    private final Direction.Axis axis;
    private final PressurizedTankBlockEntity start;
    private List<PressurizedTankBlockEntity> best = List.of();
    private GasStack contents = GasStack.EMPTY;

    private TankConnectivity(PressurizedTankBlockEntity start) {
        this.start = start;
        level = start.getLevel();
        state = start.getBlockState();
        axis = PressurizedTankBlock.axis(state);
    }

    static void form(PressurizedTankBlockEntity start) {
        if (start.isCreativeTank())
            return;

        new TankConnectivity(start).search();
        start.updateFrame();
    }

    private BlockPos offset(BlockPos pos, int a, int b, int length) {
        return switch (axis) {
            case X -> pos.offset(length, a, b);
            case Y -> pos.offset(a, length, b);
            case Z -> pos.offset(a, b, length);
        };
    }

    private PressurizedTankBlockEntity part(BlockPos pos) {
        if (!level.hasChunkAt(pos) || !PressurizedTankBlock.matches(state, level.getBlockState(pos)))
            return null;

        return level.getBlockEntity(pos) instanceof PressurizedTankBlockEntity tank && !tank.isRemoved() ? tank : null;
    }

    private void search() {
        BlockPos pos = start.getBlockPos();
        for (int a = 0; a < MAX_WIDTH; a++) {
            for (int b = 0; b < MAX_WIDTH; b++) {
                BlockPos origin = offset(pos, -a, -b, 0);
                if (part(origin) == null)
                    continue;

                for (int width = Math.max(a, b) + 1; width <= MAX_WIDTH; width++) {
                    BlockPos first = origin;
                    for (int i = 1; i < MAX_LENGTH && layerExists(offset(first, 0, 0, -1), width); i++) {
                        first = offset(first, 0, 0, -1);
                    }

                    consider(first, width);
                    if (!first.equals(origin))
                        consider(origin, width);
                }
            }
        }

        if (best.size() > start.members().size())
            start.connect(best, contents);
    }

    private boolean layerExists(BlockPos origin, int width) {
        for (int a = 0; a < width; a++) {
            for (int b = 0; b < width; b++) {
                if (part(offset(origin, a, b, 0)) == null)
                    return false;
            }
        }
        return true;
    }

    private void consider(BlockPos origin, int width) {
        List<PressurizedTankBlockEntity> parts = new ArrayList<>();
        Set<BlockPos> controllers = new HashSet<>();
        GasStack total = GasStack.EMPTY;
        int expected = 0;
        boolean included = false;

        for (int length = 0; length < MAX_LENGTH; length++) {
            for (int a = 0; a < width; a++) {
                for (int b = 0; b < width; b++) {
                    var tank = part(offset(origin, a, b, length));
                    if (tank == null)
                        return;

                    included |= tank == start;
                    parts.add(tank);
                    if (!controllers.add(tank.getController()))
                        continue;

                    expected += tank.members().size();
                    GasStack gas = tank.getGasHandler().getGasInTank(0);
                    if (gas.isEmpty())
                        continue;

                    if (total.isEmpty()) {
                        total = gas;
                    } else {
                        Optional<GasStack> merged = GasStack.merge(total, gas);
                        if (merged.isEmpty())
                            return;

                        total = merged.get();
                    }
                }
            }

            if (included && expected == parts.size() && controllers.size() > 1 && parts.size() > best.size()
                && (long) parts.size() * FluidTankBlockEntity.getCapacityMultiplier() <= Integer.MAX_VALUE) {
                best = List.copyOf(parts);
                contents = total;
            }
        }
    }
}
