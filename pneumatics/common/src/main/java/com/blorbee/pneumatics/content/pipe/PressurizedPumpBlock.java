package com.blorbee.pneumatics.content.pipe;

import com.blorbee.pneumatics.registry.PneumaticsBlockEntities;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

public class PressurizedPumpBlock extends DirectionalKineticBlock implements ICogWheel, ProperWaterloggedBlock, IBE<PressurizedPumpBlockEntity> {
    public PressurizedPumpBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = ProperWaterloggedBlock.withWater(context.getLevel(), super.getStateForPlacement(context), pos);
        if (context.isSecondaryUseActive())
            return state;

        Direction facing = state.getValue(FACING);
        Direction connected = null;

        for (Direction side : Direction.values()) {
            if (!PressurizedPipeBlock.connects(context.getLevel(), pos.relative(side), side))
                continue;

            if (side.getAxis() == facing.getAxis())
                return state;

            connected = side;
        }

        return connected == null ? state : state.setValue(FACING, connected);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return fluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        updateWater(level, state, pos);
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction face) {
        return state.setValue(FACING, state.getValue(FACING).getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AllShapes.PUMP.get(state.getValue(FACING));
    }

    @Override
    public Class<PressurizedPumpBlockEntity> getBlockEntityClass() {
        return PressurizedPumpBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PressurizedPumpBlockEntity> getBlockEntityType() {
        return PneumaticsBlockEntities.PRESSURIZED_PUMP.get();
    }
}
