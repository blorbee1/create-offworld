package com.blorbee.atmos.content.pipe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class PressurizedValveRenderer extends KineticBlockEntityRenderer<PressurizedValveBlockEntity> {
    public PressurizedValveRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(PressurizedValveBlockEntity valve, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        renderRotatingBuffer(valve, CachedBuffers.block(KINETIC_BLOCK, shaft(getRotationAxisOf(valve))), pose, buffers.getBuffer(RenderType.solid()), light);
    }
}
