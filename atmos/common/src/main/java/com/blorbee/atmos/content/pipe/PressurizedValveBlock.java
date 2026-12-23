package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.registry.AtmosBlockEntities;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class PressurizedValveBlock extends DirectionalAxisKineticBlock implements IBE<PressurizedValveBlockEntity>, ProperWaterloggedBlock {
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    public PressurizedValveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(OPEN, WATERLOGGED));
    }

    public Direction.Axis pipeAxis(BlockState state) {
        Direction.Axis facing = state.getValue(FACING).getAxis();
        Direction.Axis shaft = getRotationAxis(state);

        for (Direction.Axis axis : Direction.Axis.values()) {
            if (axis != shaft && axis != facing)
                return axis;
        }

        throw new IllegalStateException("Valve requires perpendicular axes");
    }

    @Override
    protected boolean prefersConnectionTo(LevelReader level, BlockPos pos, Direction facing, boolean shaftAxis) {
        if (!shaftAxis)
            return PressurizedPipeBlock.connects(level, pos.relative(facing), facing);

        return super.prefersConnectionTo(level, pos, facing, true);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withWater(super.getStateForPlacement(context), context);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        updateWater(level, state, pos);
        return state;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return fluidState(state);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AllShapes.FLUID_VALVE.get(pipeAxis(state));
    }

    @Override
    public Class<PressurizedValveBlockEntity> getBlockEntityClass() {
        return PressurizedValveBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PressurizedValveBlockEntity> getBlockEntityType() {
        return AtmosBlockEntities.PRESSURIZED_VALVE.get();
    }
}
