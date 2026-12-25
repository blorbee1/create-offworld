package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.client.GasVolume;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

public class GlassPressurizedPipeRenderer extends SafeBlockEntityRenderer<GlassPressurizedPipeBlockEntity> {
    private static final Map<Direction.Axis, GasVolume> VOLUMES = new EnumMap<>(Direction.Axis.class);

    public GlassPressurizedPipeRenderer(BlockEntityRendererProvider.Context context) {}

    private static GasVolume volume(Direction.Axis axis) {
        EnumSet<Direction> sides = EnumSet.allOf(Direction.class);
        sides.removeIf(side -> side.getAxis() == axis);

        double radius = 2.75 / 16;
        double x = axis == Direction.Axis.X ? .5 : radius;
        double y = axis == Direction.Axis.Y ? .5 : radius;
        double z = axis == Direction.Axis.Z ? .5 : radius;

        return new GasVolume(new AABB(.5 - x, .5 - y, .5 - z, .5 + x, .5 + y, .5 + z), sides);
    }

    private static GasVolume section(Direction direction, float start, float end) {
        Direction.Axis axis = direction.getAxis();
        GasVolume volume = VOLUMES.computeIfAbsent(axis, GlassPressurizedPipeRenderer::volume);
        if (start == 0 && end == 1)
            return volume;

        AABB bounds = volume.bounds();
        if (direction.getAxisDirection() == Direction.AxisDirection.NEGATIVE) {
            float previousStart = start;
            start = 1 - end;
            end = 1 - previousStart;
        }

        double min = Mth.lerp(start, bounds.min(axis), bounds.max(axis));
        double max = Mth.lerp(end, bounds.min(axis), bounds.max(axis));

        AABB visible = switch (axis) {
            case X -> new AABB(min, bounds.minY, bounds.minZ, max, bounds.maxY, bounds.maxZ);
            case Y -> new AABB(bounds.minX, min, bounds.minZ, bounds.maxX, max, bounds.maxZ);
            case Z -> new AABB(bounds.minX, bounds.minY, min, bounds.maxX, bounds.maxY, max);
        };

        return new GasVolume(visible, volume.sides());
    }

    @Override
    protected void renderSafe(GlassPressurizedPipeBlockEntity pipe, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction direction = pipe.direction();
        if (direction == null)
            return;

        float start = pipe.trailingEdge(partialTicks);
        float end = pipe.leadingEdge(partialTicks);
        if (end <= start)
            return;

        float time = (pipe.getLevel().getGameTime() % 100000) + partialTicks;
        section(direction, start, end)
            .render(pose.last(), buffers, pipe.getBlockPos(), time, pipe.color(), .78f, direction, light, overlay);
    }
}
