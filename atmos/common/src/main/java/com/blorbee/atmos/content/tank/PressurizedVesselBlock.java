package com.blorbee.atmos.content.tank;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class PressurizedVesselBlock extends PressurizedTankBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    public PressurizedVesselBlock(Properties properties) {
        super(properties, false);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState adjacent = context.getLevel().getBlockState(context.getClickedPos().relative(context.getClickedFace().getOpposite()));
        Direction.Axis axis = context.getHorizontalDirection().getAxis();

        if (context.getPlayer() == null || !context.getPlayer().isShiftKeyDown())
            axis = adjacent.getOptionalValue(AXIS).orElse(axis);
        return defaultBlockState().setValue(AXIS, axis);
    }

//    @Override
//    public BlockState rotate(BlockState state, Rotation rotation) {
//        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
//    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction face) {
        return state.cycle(AXIS);
    }
}
