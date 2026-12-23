package com.blorbee.pneumatics.content.pipe;

import com.blorbee.pneumatics.api.PneumaticsCapabilities;
import com.blorbee.pneumatics.api.storage.IGasHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public record GasPipeRoute(List<Step> steps, BlockPos endpoint, Direction face) {
    record Step(BlockPos pos, Direction incoming) {}

    static GasPipeRoute trace(Level level, BlockPos start, Direction side, int range, Set<BlockPos> visited) {
        List<Step> steps = new ArrayList<>();
        BlockPos pos = start.relative(side);
        while (level.hasChunkAt(pos) && !visited.contains(pos)) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof PressurizedPipeBlock))
                return new GasPipeRoute(steps, pos, side.getOpposite());

            Direction incoming = side.getOpposite();
            if (steps.size() == range || !state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(incoming)))
                break;

            steps.add(new Step(pos, incoming));
            visited.add(pos);
            Direction next = null;

            for (Direction exit : Direction.values()) {
                if (exit == incoming || !state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(exit)))
                    continue;

                if (next != null)
                    return new GasPipeRoute(steps, null, null);

                next = exit;
            }

            if (next == null)
                break;

            side = next;
            pos = pos.relative(side);
        }

        return new GasPipeRoute(steps, null, null);
    }

    IGasHandler handler(Level level) {
        return endpoint == null ? null : level.getCapability(PneumaticsCapabilities.GAS_HANDLER_BLOCK, endpoint, face);
    }
}
