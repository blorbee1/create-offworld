package com.blorbee.atmos.content.tank;

import com.blorbee.atmos.api.gas.GasStack;
import com.blorbee.atmos.content.canister.GasCanisterItem;
import com.blorbee.atmos.registry.AtmosBlockEntities;
import com.blorbee.atmos.registry.AtmosItems;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import static com.blorbee.atmos.api.storage.IGasHandler.Action.EXECUTE;

public class PressurizedTankBlock extends Block implements IWrenchable, IBE<PressurizedTankBlockEntity> {
    public static final BooleanProperty WINDOW = BooleanProperty.create("window");
    public static final BooleanProperty WIDE = BooleanProperty.create("wide");
    private final boolean creative;

    public PressurizedTankBlock(Properties properties, boolean creative) {
        super(properties);
        this.creative = creative;

        BlockState state = defaultBlockState().setValue(WINDOW, true).setValue(WIDE, false);
        for (var property : PipeBlock.PROPERTY_BY_DIRECTION.values()) {
            state = state.setValue(property, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WINDOW, WIDE);
        PipeBlock.PROPERTY_BY_DIRECTION.values().forEach(builder::add);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (creative)
            return IWrenchable.super.onWrenched(state, context);

        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PressurizedTankBlockEntity tank) {
            boolean visible = !state.getValue(WINDOW);
            for (PressurizedTankBlockEntity part : tank.members()) {
                BlockState member = part.getBlockState();
                if (member.is(this))
                    level.setBlock(part.getBlockPos(), member.setValue(WINDOW, visible), Block.UPDATE_CLIENTS);
            }
            IWrenchable.playRotateSound(level, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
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
        return AtmosBlockEntities.PRESSURIZED_TANK.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.isCreative() || !stack.is(AtmosItems.GAS_CANISTER.get()))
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
