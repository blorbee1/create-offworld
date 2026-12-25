package com.blorbee.atmos.content.tank;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.client.GasVolume;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

public class PressurizedTankRenderer extends SafeBlockEntityRenderer<PressurizedTankBlockEntity> {
    private static final RenderType PLATE = RenderType.entitySolid(Atmos.id("textures/block/pressurized_tank_top_connected.png"));
    private static final ModelPart.Cube[] INNER_PLATE = innerPlate();
    private static final Map<BlockState, GasVolume> VOLUMES = new HashMap<>();

    public PressurizedTankRenderer(BlockEntityRendererProvider.Context context) {}

    private static GasVolume volume(BlockState state) {
        EnumSet<Direction> sides = EnumSet.noneOf(Direction.class);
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
                from[index] = end ? 4 : 1.375f;
            else
                to[index] = end ? 12 : 14.625f;
        }

        return new GasVolume(new AABB(from[0] / 16, from[1] / 16, from[2] / 16, to[0] / 16, to[1] / 16, to[2] / 16), sides);
    }

    private static ModelPart.Cube[] innerPlate() {
        ModelPart.Cube[] tiles = new ModelPart.Cube[9];
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                tiles[3 * x + z] = new ModelPart.Cube(16, 0, 16 * (x - 1), 4, 16 * (z - 1),
                    16, 0, 16, 0, 0, 0, false, 64, 64, EnumSet.of(Direction.UP));
            }
        }
        return tiles;
    }

    private static int plateLight(Level level, BlockPos center, Direction inward) {
        BlockPos sample = center.relative(inward);
        int sky = 0;
        int block = 0;

        for (Direction side : Direction.values()) {
            if (side.getAxis() == inward.getAxis())
                continue;

            BlockPos edge = sample.relative(side);
            sky = Math.max(sky, level.getBrightness(LightLayer.SKY, edge));
            block = Math.max(block, level.getBrightness(LightLayer.BLOCK, edge));
        }

        return sky << 20 | block << 4;
    }

    private static boolean isPlateCenter(BlockState state) {
        if (!state.getValue(PressurizedTankBlock.WIDE))
            return false;

        Direction.Axis axis = PressurizedTankBlock.axis(state);
        boolean atEnd = false;
        for (Direction side : Direction.values()) {
            if (state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)))
                continue;

            if (side.getAxis() != axis)
                return false;

            atEnd = true;
        }

        return atEnd;
    }

    @Override
    public boolean shouldRenderOffScreen(PressurizedTankBlockEntity tank) {
        return isPlateCenter(tank.getBlockState());
    }

    @Override
    public AABB getRenderBoundingBox(PressurizedTankBlockEntity tank) {
        AABB bounds = new AABB(tank.getBlockPos());
        BlockState state = tank.getBlockState();
        if (!isPlateCenter(state))
            return bounds;

        Direction.Axis axis = PressurizedTankBlock.axis(state);
        return bounds.inflate(axis == Direction.Axis.X ? 0 : 1, axis == Direction.Axis.Y ? 0 : 1,
            axis == Direction.Axis.Z ? 0 : 1);
    }

    private static void renderPlates(PressurizedTankBlockEntity tank, PoseStack pose, MultiBufferSource buffers, int overlay) {
        BlockState state = tank.getBlockState();
        if (!isPlateCenter(state))
            return;

        Direction.Axis axis = PressurizedTankBlock.axis(state);
        Level level = tank.getLevel();
        for (Direction end : Direction.values()) {
            if (end.getAxis() != axis || state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(end)))
                continue;

            Direction inward = end.getOpposite();
            int light = plateLight(level, tank.getBlockPos(), inward);
            int shade = Math.round(level.getShade(inward, true) * 255);
            int color = 0xff000000 | shade * 0x010101;

            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(inward.getRotation());
            pose.translate(-0.5, -0.5, -0.5);

            VertexConsumer buffer = buffers.getBuffer(PLATE);
            for (ModelPart.Cube tile : INNER_PLATE) {
                tile.compile(pose.last(), buffer, light, overlay, color);
            }

            pose.popPose();
        }
    }

    @Override
    protected void renderSafe(PressurizedTankBlockEntity tank, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        renderPlates(tank, pose, buffers, overlay);
        int color = tank.getGasColor();
        if (color == 0 || !tank.getBlockState().getValue(PressurizedTankBlock.WINDOW))
            return;

        float fill = tank.getFillFraction();
        float density = .16f + .84f * fill;
        float time = (tank.getLevel().getGameTime() % 100000) + partialTicks;
        BlockPos local = tank.getBlockPos().subtract(tank.getController());
        VOLUMES.computeIfAbsent(tank.getBlockState(), PressurizedTankRenderer::volume)
            .render(pose.last(), buffers, local, time, color, density, null, light, overlay);
    }
}
