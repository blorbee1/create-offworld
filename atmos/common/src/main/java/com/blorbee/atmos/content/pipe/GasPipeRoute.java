package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.api.AtmosCapabilities;
import com.blorbee.atmos.api.storage.IGasHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

public record GasPipeRoute(List<Step> steps, BlockPos endpoint, Direction face) {
    record Step(BlockPos pos, Direction incoming) {}
    private record Search(BlockPos pos, Direction face, List<Step> steps) {}

    static List<GasPipeRoute> trace(Level level, BlockPos start, Direction side, int range, Set<BlockPos> visited) {
        List<GasPipeRoute> routes = new ArrayList<>();
        Queue<Search> queue = new ArrayDeque<>();
        queue.add(new Search(start.relative(side), side.getOpposite(), List.of()));

        while (!queue.isEmpty()) {
            Search next = queue.remove();
            if (!level.hasChunkAt(next.pos) || visited.contains(next.pos))
                continue;

            BlockState state = level.getBlockState(next.pos);
            if (!(state.getBlock() instanceof PressurizedPipeBlock) && !(state.getBlock() instanceof PressurizedValveBlock)) {
                routes.add(new GasPipeRoute(next.steps, next.pos, next.face));
                continue;
            }

            if (next.steps.size() == range || !open(state, next.face) || !visited.add(next.pos))
                continue;

            List<Step> steps = new ArrayList<>(next.steps);
            steps.add(new Step(next.pos, next.face));
            routes.add(new GasPipeRoute(steps, null, null));
            for (Direction exit : Direction.values()) {
                if (exit != next.face && open(state, exit))
                    queue.add(new Search(next.pos.relative(exit), exit.getOpposite(), steps));
            }
        }

        return routes;
    }

    private static boolean open(BlockState state, Direction side) {
        if (state.getBlock() instanceof PressurizedValveBlock valve)
            return state.getValue(PressurizedValveBlock.OPEN) && valve.pipeAxis(state) == side.getAxis();

        return state.getBlock() instanceof PressurizedPipeBlock pipe && pipe.isOpenAt(state, side);
    }

    IGasHandler handler(Level level) {
        return endpoint == null ? null : level.getCapability(AtmosCapabilities.GAS_HANDLER_BLOCK, endpoint, face);
    }
}
