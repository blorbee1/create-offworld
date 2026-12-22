package com.blorbee.pneumatics.content.tank;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.content.canister.GasCanisterItem;
import com.blorbee.pneumatics.registry.PneumaticsBlockEntities;
import com.blorbee.pneumatics.registry.PneumaticsItems;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.EXECUTE;

public class PressurizedTankBlock extends Block implements IBE<PressurizedTankBlockEntity> {
    private final boolean creative;

    public PressurizedTankBlock(Properties properties, boolean creative) {
        super(properties);
        this.creative = creative;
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
