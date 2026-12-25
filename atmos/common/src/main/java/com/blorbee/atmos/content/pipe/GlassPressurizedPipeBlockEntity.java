package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.registry.AtmosGases;
import com.simibubi.create.foundation.blockEntity.SyncedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class GlassPressurizedPipeBlockEntity extends SyncedBlockEntity {
    private Direction direction;
    private int color;
    private float speed;
    private float startProgress;
    private long startTick;
    private long stopTick = -1;
    private int distance;

    public GlassPressurizedPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    void setFlow(GasPipeFlows.Flow flow) {
        if (flow == null) {
            if (direction != null && stopTick < 0) {
                stopTick = level.getGameTime();
                sendData();
            }
            return;
        }

        int tint = level.registryAccess().registryOrThrow(AtmosGases.REGISTRY).get(flow.gas()).color();
        distance = flow.distance();
        if (stopTick < 0 && direction == flow.direction() && color == tint && speed == flow.speed())
            return;

        direction = flow.direction();
        color = tint;
        speed = flow.speed();
        startTick = level.getGameTime();
        startProgress = flow.progress() - speed;
        stopTick = -1;
        sendData();
    }

    Direction direction() {
        return direction;
    }

    int color() {
        return color;
    }

    public float leadingEdge(float partialTicks) {
        if (direction == null)
            return 0;
        return Mth.clamp(startProgress + (level.getGameTime() - startTick + partialTicks) * speed, 0, 1);
    }

    public float trailingEdge(float partialTicks) {
        if (stopTick < 0)
            return 0;
        return Mth.clamp((level.getGameTime() - stopTick + partialTicks) * speed - distance, 0, 1);
    }

    @Override
    public @NotNull CompoundTag writeClient(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeClient(tag, registries);

        if (direction != null && trailingEdge(0) < 1) {
            tag.putByte("Direction", (byte) direction.get3DDataValue());
            tag.putInt("Color", color);
            tag.putFloat("Speed", speed);
            tag.putFloat("StartProgress", startProgress);
            tag.putLong("StartTick", startTick);
            tag.putLong("StopTick", stopTick);
            tag.putInt("Distance", distance);
        }

        return tag;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);

        direction = tag.contains("Direction") ? Direction.from3DDataValue(tag.getByte("Direction")) : null;
        color = tag.getInt("Color");
        speed = tag.getFloat("Speed");
        startProgress = tag.getFloat("StartProgress");
        startTick = tag.getLong("StartTick");
        stopTick = tag.contains("StopTick") ? tag.getLong("StopTick") : -1;
        distance = tag.getInt("Distance");
    }
}
