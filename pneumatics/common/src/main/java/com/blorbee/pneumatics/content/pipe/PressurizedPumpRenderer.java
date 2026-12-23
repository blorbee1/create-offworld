package com.blorbee.pneumatics.content.pipe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class PressurizedPumpRenderer extends KineticBlockEntityRenderer<PressurizedPumpBlockEntity> {
    public PressurizedPumpRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(PressurizedPumpBlockEntity pump, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        renderRotatingBuffer(pump, CachedBuffers.partialFacing(AllPartialModels.MECHANICAL_PUMP_COG, pump.getBlockState()),
            pose, buffers.getBuffer(RenderType.solid()), light);
    }
}
