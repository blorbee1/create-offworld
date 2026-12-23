package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.api.AtmosCapabilities;
import com.blorbee.atmos.registry.AtmosBlocks;
import com.blorbee.atmos.content.tank.PressurizedTankBlock;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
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
        registerDefaultState(alongAxis(defaultBlockState().setValue(WATERLOGGED, false), Direction.Axis.Y));
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, SOUTH, EAST, WEST, UP, DOWN, WATERLOGGED);
    }

    static boolean connects(LevelReader level, BlockPos pos, Direction side) {
        if (!level.hasChunkAt(pos))
            return false;

        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof PressurizedPumpBlock)
            return state.getValue(PressurizedPumpBlock.FACING).getAxis() == side.getAxis();

        if (state.getBlock() instanceof PressurizedValveBlock valve)
            return valve.pipeAxis(state) == side.getAxis();

        if (state.getBlock() instanceof PressurizedPipeBlock pipe)
            return !pipe.fixedConnections() || pipe.isOpenAt(state, side.getOpposite());

        return state.getBlock() instanceof PressurizedTankBlock
            || level instanceof Level world && world.getCapability(AtmosCapabilities.GAS_HANDLER_BLOCK, pos, side.getOpposite()) != null;
    }

    boolean isOpenAt(BlockState state, Direction side) {
        return state.getValue(PROPERTY_BY_DIRECTION.get(side));
    }

    protected boolean fixedConnections() {
        return false;
    }

    static BlockState alongAxis(BlockState state, Direction.Axis axis) {
        for (Direction side : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(side), side.getAxis() == axis);
        }
        return state;
    }

    static BlockState copyConnections(BlockState from, BlockState to) {
        for (Direction side : Direction.values()) {
            to = to.setValue(PROPERTY_BY_DIRECTION.get(side), from.getValue(PROPERTY_BY_DIRECTION.get(side)));
        }
        return to.setValue(WATERLOGGED, from.getValue(WATERLOGGED));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        Direction.Axis axis = null;

        for (Direction.Axis candidate : Direction.Axis.values()) {
            if (state.equals(alongAxis(state, candidate))) {
                axis = candidate;
                break;
            }
        }

        if (axis == null) {
            Vec3 hit = context.getClickLocation().subtract(Vec3.atCenterOf(pos));
            double closest = Double.MAX_VALUE;
            for (Direction side : Direction.values()) {
                if (side.getAxis() == face.getAxis())
                    continue;

                double distance = Vec3.atLowerCornerOf(side.getNormal()).scale(.5).distanceToSqr(hit);
                if (distance < closest) {
                    closest = distance;
                    axis = side.getAxis();
                }
            }
        }

        if (axis == null || axis == face.getAxis())
            return InteractionResult.PASS;

        if (!level.isClientSide)
            level.setBlockAndUpdate(pos, alongAxis(AtmosBlocks.GLASS_PRESSURIZED_PIPE.getDefaultState(), axis)
                .setValue(WATERLOGGED, state.getValue(WATERLOGGED)));

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // TODO: replace "true" with a check to see if the current item is not an airtight casing (when the casing is added)
        if (fixedConnections() || stack.isEmpty() || true)
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (!level.isClientSide && level.setBlockAndUpdate(pos, EncasedPressurizedPipeBlock.encasedState(state))) {
            if (!player.getAbilities().instabuild)
                stack.shrink(1);
        }

        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult hit, LevelReader level, BlockPos pos, Player player) {
        return AtmosBlocks.PRESSURIZED_PIPE.asStack();
    }

    InteractionResult unwrap(BlockState state, UseOnContext context) {
        Level level = context.getLevel();

        if (!level.isClientSide) {
            BlockPos pos = context.getClickedPos();
            PressurizedPipeBlock pipe = AtmosBlocks.PRESSURIZED_PIPE.get();
            BlockState bare = copyConnections(state, pipe.defaultBlockState());
            Direction preferred = context.getClickedFace();

            for (Direction side : Direction.values()) {
                if (isOpenAt(state, side)) {
                    preferred = side;
                    break;
                }
            }

            level.setBlockAndUpdate(pos, pipe.connections(bare, level, pos, preferred));
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private BlockState connections(BlockState state, LevelAccessor level, BlockPos pos, Direction preferred) {
        BlockState previous = state;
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

        if (count == 0) {
            for (Direction.Axis axis : Direction.Axis.values()) {
                if (previous.equals(alongAxis(previous, axis)))
                    return previous;
            }
        }

        return count < 2 ? alongAxis(state, last.getAxis()) : state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Direction preferred = context.getNearestLookingDirection();

        return connections(alongAxis(defaultBlockState(), preferred.getAxis()), context.getLevel(), pos, preferred)
            .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).getType() == Fluids.WATER);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED))
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));

        if (fixedConnections())
            return state;

        if (!state.getValue(PROPERTY_BY_DIRECTION.get(side)) && !connects(level, neighborPos, side))
            return state;

        return connections(state, level, pos, side);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
}
