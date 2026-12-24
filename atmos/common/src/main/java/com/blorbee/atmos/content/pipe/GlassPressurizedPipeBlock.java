package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.registry.AtmosBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class GlassPressurizedPipeBlock extends PressurizedPipeBlock implements IBE<GlassPressurizedPipeBlockEntity> {
    public static final MapCodec<GlassPressurizedPipeBlock> CODEC = simpleCodec(GlassPressurizedPipeBlock::new);

    public GlassPressurizedPipeBlock(Properties properties) {
        super(properties);

        registerDefaultState(alongAxis(defaultBlockState(), Direction.Axis.Y));
    }

    public static Direction.Axis axis(BlockState state) {
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (state.equals(alongAxis(state, axis)))
                return axis;
        }

        for (Direction side : Direction.values()) {
            if (state.getValue(PROPERTY_BY_DIRECTION.get(side)))
                return side.getAxis();
        }

        return Direction.Axis.Y;
    }

    @Override
    public boolean isOpenAt(BlockState state, Direction side) {
        return axis(state) == side.getAxis();
    }

    @Override
    protected boolean fixedConnections() {
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return super.getShape(alongAxis(state, axis(state)), level, pos, context);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return unwrap(state, context);
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    public Class<GlassPressurizedPipeBlockEntity> getBlockEntityClass() {
        return GlassPressurizedPipeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends GlassPressurizedPipeBlockEntity> getBlockEntityType() {
        return AtmosBlockEntities.GLASS_PRESSURIZED_PIPE.get();
    }
}
