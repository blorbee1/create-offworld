package com.blorbee.pneumatics.content.tank;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.content.canister.GasCanisterItem;
import com.blorbee.pneumatics.registry.PneumaticsBlockEntities;
import com.blorbee.pneumatics.registry.PneumaticsItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.EXECUTE;

public class PressurizedTankBlock extends Block implements IWrenchable, IBE<PressurizedTankBlockEntity> {
    private final boolean creative;

    public PressurizedTankBlock(Properties properties, boolean creative) {
        super(properties);
        this.creative = creative;
        BlockState state = defaultBlockState();
        for (var property : PipeBlock.PROPERTY_BY_DIRECTION.values()) {
            state = state.setValue(property, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        PipeBlock.PROPERTY_BY_DIRECTION.values().forEach(builder::add);
    }

    public static Direction.Axis axis(BlockState state) {
        return state.getOptionalValue(PressurizedVesselBlock.AXIS).orElse(Direction.Axis.Y);
    }

    static boolean matches(BlockState state, BlockState other) {
        return other.is(state.getBlock()) && axis(state) == axis(other);
    }

    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction face) {
        return state;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!creative && !level.isClientSide && !matches(state, old))
            level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !matches(state, next) && level.getBlockEntity(pos) instanceof PressurizedTankBlockEntity tank)
            tank.split(!next.is(this));

        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof PressurizedTankBlockEntity tank)
            TankConnectivity.form(tank);
    }

    public boolean isCreative() {
        return creative;
    }

    @Override
    public Class<PressurizedTankBlockEntity> getBlockEntityClass() {
        return PressurizedTankBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PressurizedTankBlockEntity> getBlockEntityType() {
        return PneumaticsBlockEntities.PRESSURIZED_TANK.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.isCreative() || !stack.is(PneumaticsItems.GAS_CANISTER.get()))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        GasStack sample = GasCanisterItem.contents(stack);
        if (sample.isEmpty())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PressurizedTankBlockEntity tank) {
            if (isCreative())
                tank.select(sample);
            else
                tank.getGasHandler().fill(sample, EXECUTE);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
