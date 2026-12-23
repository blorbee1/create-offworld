package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.Atmos;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

import java.util.EnumSet;

public class GlassPressurizedPipeRenderer extends SafeBlockEntityRenderer<GlassPressurizedPipeBlockEntity> {
    private static final RenderType GAS = RenderType.entityTranslucent(Atmos.id("textures/block/tank_gas.png"));
    private static final ModelPart.Cube SAMPLE = new ModelPart.Cube(0, 0, -2, -2, -2, 4, 4, 4,
        0, 0, 0, false, 64, 32, EnumSet.allOf(Direction.class));

    public GlassPressurizedPipeRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(GlassPressurizedPipeBlockEntity pipe, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction direction = pipe.direction();
        if (direction == null)
            return;

        float offset = ((pipe.getLevel().getGameTime() % 12 + partialTicks) / 12f - .5f) * .7f;
        pose.pushPose();
        pose.translate(.5 + direction.getStepX() * offset, .5 + direction.getStepY() * offset, .5 + direction.getStepZ() * offset);
        SAMPLE.compile(pose.last(), buffers.getBuffer(GAS), light, overlay, 0x99000000 | pipe.color());
        pose.popPose();
    }
}
