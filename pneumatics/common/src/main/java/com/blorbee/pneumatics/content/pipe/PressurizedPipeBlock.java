package com.blorbee.pneumatics.content.pipe;

import com.blorbee.pneumatics.api.PneumaticsCapabilities;
import com.blorbee.pneumatics.content.tank.PressurizedTankBlock;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

public class PressurizedPipeBlock extends PipeBlock implements SimpleWaterloggedBlock, IWrenchable {
    public static final MapCodec<PressurizedPipeBlock> CODEC = simpleCodec(PressurizedPipeBlock::new);

    public PressurizedPipeBlock(Properties properties) {
        super(4 / 16f, properties);
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN, WATERLOGGED);
    }

    static boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        if (!level.hasChunkAt(pos))
            return false;

        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof PressurizedPumpBlock)
            return state.getValue(PressurizedPumpBlock.FACING).getAxis() == side.getAxis();

        return state.getBlock() instanceof PressurizedPipeBlock || state.getBlock() instanceof PressurizedTankBlock
            || level instanceof Level world && world.getCapability(PneumaticsCapabilities.GAS_HANDLER_BLOCK, pos, side.getOpposite()) != null;
    }

    private BlockState connections(BlockState state, LevelAccessor level, BlockPos pos, Direction preferred) {
        int count = 0;
        Direction last = preferred;

        for (Direction side : Direction.values()) {
            boolean connected = connects(level, pos.relative(side), side);
            state = state.setValue(PROPERTY_BY_DIRECTION.get(side), connected);
            if (connected) {
                last = side;
                count++;
            }
        }

        if (count < 2)
            return state.setValue(PROPERTY_BY_DIRECTION.get(last), true).setValue(PROPERTY_BY_DIRECTION.get(last.getOpposite()), true);

        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();

        return connections(defaultBlockState(), context.getLevel(), pos, context.getNearestLookingDirection())
            .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).getType() == Fluids.WATER);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED))
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));

        if (!state.getValue(PROPERTY_BY_DIRECTION.get(side)) && !connects(level, neighborPos, side))
            return state;

        return connections(state, level, pos, side);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
}
