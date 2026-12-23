package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.registry.AtmosBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EncasedPressurizedPipeBlock extends PressurizedPipeBlock {
    public static final MapCodec<EncasedPressurizedPipeBlock> CODEC = simpleCodec(EncasedPressurizedPipeBlock::new);

    public EncasedPressurizedPipeBlock(Properties properties) {
        super(properties);

        BlockState closed = defaultBlockState();
        for (Direction side : Direction.values()) {
            closed = closed.setValue(PROPERTY_BY_DIRECTION.get(side), false);
        }
        registerDefaultState(closed);
    }

    public static BlockState encasedState(BlockState pipe) {
        return copyConnections(pipe, AtmosBlocks.ENCASED_PRESSURIZED_PIPE.getDefaultState());
    }

    @Override
    protected boolean fixedConnections() {
        return true;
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
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }
}
