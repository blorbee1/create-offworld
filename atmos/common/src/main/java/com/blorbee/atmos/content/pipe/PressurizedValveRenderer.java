package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.registry.AtmosPartialModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public class PressurizedValveRenderer extends KineticBlockEntityRenderer<PressurizedValveBlockEntity> {
    public PressurizedValveRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(PressurizedValveBlockEntity valve, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction.Axis shaftAxis = getRotationAxisOf(valve);
        VertexConsumer solid = buffers.getBuffer(RenderType.solid());
        renderRotatingBuffer(valve, CachedBuffers.block(KINETIC_BLOCK, shaft(shaftAxis)), pose, solid, light);

        BlockState state = valve.getBlockState();
        Direction facing = state.getValue(PressurizedValveBlock.FACING);
        Direction.Axis pipeAxis = ((PressurizedValveBlock) state.getBlock()).pipeAxis(state);
        float offset = pipeAxis.isVertical() || shaftAxis == Direction.Axis.X ? 90 : 0;

        CachedBuffers.partial(AtmosPartialModels.VALVE_POINTER, state)
            .center()
            .rotateYDegrees(AngleHelper.horizontalAngle(facing))
            .rotateXDegrees(facing == Direction.UP ? 0 : facing == Direction.DOWN ? 180 : 90)
            .rotateYDegrees(offset - 90 * valve.getOpening(partialTicks))
            .uncenter()
            .light(light)
            .renderInto(pose, solid);
    }
}
