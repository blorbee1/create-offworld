package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.registry.AtmosGases;
import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class GlassPressurizedPipeBlockEntity extends SyncedBlockEntity {
    private Direction direction;
    private int color;

    public GlassPressurizedPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    void setFlow(ResourceLocation gas, Direction direction) {
        int color = gas == null ? 0 : level.registryAccess().registryOrThrow(AtmosGases.REGISTRY).get(gas).color();
        if (direction == this.direction && color == this.color)
            return;

        this.direction = direction;
        this.color = color;
        sendData();
    }

    Direction direction() {
        return direction;
    }

    int color() {
        return color;
    }

    @Override
    public @NotNull CompoundTag writeClient(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeClient(tag, registries);

        if (direction != null) {
            tag.putByte("Direction", (byte) direction.get3DDataValue());
            tag.putInt("Color", color);
        }

        return tag;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        direction = tag.contains("Direction") ? Direction.from3DDataValue(tag.getByte("Direction")) : null;
        color = tag.getInt("Color");
    }
}
