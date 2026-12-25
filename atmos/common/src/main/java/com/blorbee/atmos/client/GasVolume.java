package com.blorbee.atmos.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import java.util.EnumSet;

public record GasVolume(AABB bounds, EnumSet<Direction> sides) {
    private static final int SIZE = 128;
    private static RenderType mist;

    private static RenderType mist() {
        if (mist != null)
            return mist;

        DynamicTexture texture = new DynamicTexture(SIZE, SIZE, false);
        NativeImage pixels = texture.getPixels();
        for (int y = 0; y < SIZE; y++) {
            double v = y * Math.PI * 2 / SIZE;
            for (int x = 0; x < SIZE; x++) {
                double u = x * Math.PI * 2 / SIZE;
                double warp = .7 * Math.sin(u + 2 * v) + .45 * Math.cos(2 * u - v);
                double cloud = .48 * Math.sin(2 * u + v + warp) + .32 * Math.cos(u - 3 * v + warp)
                    + .16 * Math.sin(5 * u + 4 * v - warp) + .09 * Math.cos(9 * u - 6 * v);
                int alpha = Mth.clamp((int) (164 + 150 * cloud), 0, 255);
                int shade = Mth.clamp((int) (235 + 48 * cloud), 155, 255);
                pixels.setPixelRGBA(x, y, alpha << 24 | shade * 0x010101);
            }
        }

        texture.upload();
        mist = RenderType.entityTranslucentCull(Minecraft.getInstance().getTextureManager().register("atmos_mist", texture));

        return mist;
    }

    public void render(PoseStack.Pose pose, MultiBufferSource buffers, BlockPos origin, float time, int color, float density, Direction flow, int light, int overlay) {
        VertexConsumer buffer = buffers.getBuffer(mist());
        for (Direction face : sides) {
            Direction.Axis axis = face.getAxis();
            Direction.Axis horizontal = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
            Direction.Axis vertical = axis == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;

            boolean positive = face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            float depth = (float) (positive ? bounds.max(axis) : bounds.min(axis));
            float left = (float) bounds.min(horizontal);
            float right = (float) bounds.max(horizontal);
            float bottom = (float) bounds.min(vertical);
            float top = (float) bounds.max(vertical);

            if (positive != (axis == Direction.Axis.Z)) {
                float swap = left;
                left = right;
                right = swap;
            }

            for (int layer = 0; layer < 2; layer++) {
                float scale = layer == 0 ? .54f : .82f;
                float offset = layer == 0 ? 0 : (positive ? -.14f : .14f);
                float u = origin.get(horizontal) % 100 + (layer == 0 ? 0 : .37f);
                float v = origin.get(vertical) % 100 + (layer == 0 ? 0 : .63f);

                if (flow == null) {
                    u += time * (layer == 0 ? .003f : -.002f);
                    v += time * (layer == 0 ? .004f : .002f);
                } else {
                    float travel = time * (layer == 0 ? .065f : .045f);
                    u -= flow.getNormal().get(horizontal) * travel;
                    v -= flow.getNormal().get(vertical) * travel;
                }

                int alpha = Math.round(255 * density * (layer == 0 ? .95f : .85f));
                int mistColor = layer == 0 ? color : FastColor.ARGB32.lerp(.32f * density, color, 0xffffffff);
                int tint = alpha << 24 | mistColor & 0xffffff;

                vertex(buffer, pose, face, depth + offset, left, bottom, (u + left) * scale, (v + bottom) * scale, tint, light, overlay);
                vertex(buffer, pose, face, depth + offset, right, bottom, (u + right) * scale, (v + bottom) * scale, tint, light, overlay);
                vertex(buffer, pose, face, depth + offset, right, top, (u + right) * scale, (v + top) * scale, tint, light, overlay);
                vertex(buffer, pose, face, depth + offset, left, top, (u + left) * scale, (v + top) * scale, tint, light, overlay);
            }
        }
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Direction face, float depth, float horizontal, float vertical,
                               float u, float v, int color, int light, int overlay) {
        float x = face.getAxis() == Direction.Axis.X ? depth : horizontal;
        float y = face.getAxis() == Direction.Axis.Y ? depth : vertical;
        float z = face.getAxis() == Direction.Axis.Z ? depth : face.getAxis() == Direction.Axis.X ? horizontal : vertical;

        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(overlay).setLight(light)
            .setNormal(pose, face.getStepX(), face.getStepY(), face.getStepZ());
    }
}
