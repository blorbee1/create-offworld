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
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

public class PressurizedTankRenderer extends SafeBlockEntityRenderer<PressurizedTankBlockEntity> {
    private static final RenderType GAS = RenderType.entityTranslucentEmissive(Pneumatics.id("textures/block/tank_gas.png"), false);
    private static final Map<BlockState, ModelPart.Cube> VOLUMES = new HashMap<>();

    private static ModelPart.Cube volume(BlockState state) {
        var sides = EnumSet.noneOf(Direction.class);
        float[] from = {0, 0, 0};
        float[] to = {16, 16, 16};

        for (Direction face : Direction.values()) {
            if (state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(face)))
                continue;

            boolean end = face.getAxis() == PressurizedTankBlock.axis(state);
            if (!end)
                sides.add(face);

            int index = face.getAxis().ordinal();
            if (face.getAxisDirection() == Direction.AxisDirection.NEGATIVE)
                from[index] = end ? 4 : 1;
            else
                to[index] = end ? 12 : 15;
        }

        return new ModelPart.Cube(0, 0, from[0], from[1], from[2], to[0] - from[0], to[1] - from[1], to[2] - from[2],
            0, 0, 0, false, 64, 32, sides);
    }

    public PressurizedTankRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(PressurizedTankBlockEntity tank, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int color = tank.getGasColor();
        if (color == 0)
            return;

        VOLUMES.computeIfAbsent(tank.getBlockState(), PressurizedTankRenderer::volume)
            .compile(pose.last(), buffers.getBuffer(GAS), LightTexture.FULL_BRIGHT, overlay, color);
    }
}
