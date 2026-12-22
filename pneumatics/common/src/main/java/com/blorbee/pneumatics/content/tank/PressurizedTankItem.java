package com.blorbee.pneumatics.content.tank;

import com.simibubi.create.content.equipment.symmetryWand.SymmetryWandItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public class PressurizedTankItem extends BlockItem {
    public PressurizedTankItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        InteractionResult result = super.place(context);
        Player player = context.getPlayer();
        if (!result.consumesAction() || context.getLevel().isClientSide || player == null || player.isShiftKeyDown() || SymmetryWandItem.presentInHotbar(player))
            return result;

        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        Direction.Axis axis = face.getAxis();
        BlockPos support = pos.relative(face.getOpposite());
        if (!(level.getBlockEntity(support) instanceof PressurizedTankBlockEntity tank)
            || !tank.getBlockState().is(getBlock()) || PressurizedTankBlock.axis(tank.getBlockState()) != axis
            || !PressurizedTankBlock.matches(tank.getBlockState(), level.getBlockState(pos)))
            return result;

        BlockPos min = tank.getController();
        BlockPos max = tank.end();
        int length = max.get(axis) - min.get(axis) + 1;
        if (length >= TankConnectivity.MAX_LENGTH || tank.members().size() == length)
            return result;

        BlockPos edge = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? max : min;
        if (support.get(axis) != edge.get(axis))
            return result;

        for (PressurizedTankBlockEntity part : tank.members()) {
            if (part.getBlockPos().get(axis) != edge.get(axis))
                continue;
            if (!player.isCreative() && context.getItemInHand().isEmpty())
                break;

            BlockPos target = part.getBlockPos().relative(face);
            if (target.equals(pos) || !level.getBlockState(target).canBeReplaced()
                || !level.mayInteract(player, target) || !player.mayUseItemAt(target, face, context.getItemInHand()))
                continue;

            super.place(BlockPlaceContext.at(context, target, face));
        }

        return result;
    }
}
