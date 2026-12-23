package com.blorbee.atmos.content.pipe;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class PressurizedValveBlockEntity extends KineticBlockEntity {
    private float opening;

    public PressurizedValveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        opening = state.getValue(PressurizedValveBlock.OPEN) ? 1 : 0;
    }

    @Override
    public void tick() {
        super.tick();
        float speed = getSpeed();
        if (level.isClientSide || speed == 0)
            return;

        float previous = opening;
        opening = Mth.clamp(opening + speed / 320f, 0, 1);
        BlockState state = getBlockState();

        boolean open = state.getValue(PressurizedValveBlock.OPEN);
        if (opening != previous)
            setChanged();

        if (opening == 1 && !open || opening == 0 && open)
            level.setBlock(worldPosition, state.setValue(PressurizedValveBlock.OPEN, !open), Block.UPDATE_ALL);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);

        tag.putFloat("Opening", opening);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);

        if (tag.contains("Opening"))
            opening = Mth.clamp(tag.getFloat("Opening"), 0, 1);
    }
}
