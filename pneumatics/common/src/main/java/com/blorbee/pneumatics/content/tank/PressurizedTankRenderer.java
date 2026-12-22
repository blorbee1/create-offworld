package com.blorbee.pneumatics.content.tank;

import com.blorbee.pneumatics.Pneumatics;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

import java.util.EnumSet;

public class PressurizedTankRenderer extends SafeBlockEntityRenderer<PressurizedTankBlockEntity> {
    private static final RenderType GAS = RenderType.entityTranslucentEmissive(Pneumatics.id("textures/block/tank_gas.png"), false);
    private static final ModelPart.Cube VOLUME = new ModelPart.Cube(0, 0, 1, 4, 1, 14, 8, 14,
        0, 0, 0, false, 64, 32, EnumSet.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST));

    public PressurizedTankRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(PressurizedTankBlockEntity tank, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int color = tank.getGasColor();
        if (color != 0)
            VOLUME.compile(pose.last(), buffers.getBuffer(GAS), LightTexture.FULL_BRIGHT, overlay, color);
    }
}
