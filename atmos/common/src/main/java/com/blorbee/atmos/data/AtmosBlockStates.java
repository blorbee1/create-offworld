package com.blorbee.atmos.data;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.content.pipe.EncasedPressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.GlassPressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.PressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.PressurizedValveBlock;
import com.blorbee.atmos.content.pipe.PressurizedPumpBlock;
import com.blorbee.atmos.content.tank.PressurizedTankBlock;
import com.blorbee.atmos.content.tank.PressurizedVesselBlock;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;

public final class AtmosBlockStates {
    private static BlockModelBuilder metal(RegistrateBlockstateProvider provider, String name) {
        return provider.models().withExistingParent(name, ResourceLocation.withDefaultNamespace("block/block"))
            .texture("iron", "minecraft:block/iron_block")
            .texture("seal", "minecraft:block/gray_concrete")
            .texture("output", "minecraft:block/cyan_concrete")
            .texture("particle", "#iron");
    }

    public static void pipe(DataGenContext<Block, PressurizedPipeBlock> ctx, RegistrateBlockstateProvider provider) {
        BlockModelBuilder item = metal(provider, ctx.getName());
        item.element().from(4, 4, 0).to(12, 12, 16).textureAll("#iron").end();
        item.element().from(3, 3, 6).to(13, 13, 10).textureAll("#seal").end();

        MultiPartBlockStateBuilder builder = provider.getMultipartBuilder(ctx.getEntry());

        BlockModelBuilder core = metal(provider, "block/pipe/core");
        core.element().from(4, 4, 4).to(12, 12, 12).textureAll("#seal").end();
        builder.part().modelFile(core).addModel().end();

        BlockModelBuilder arm = metal(provider, "block/pipe/arm");
        arm.element().from(4, 4, 0).to(12, 12, 4).textureAll("#iron").end();

        for (Direction side : Direction.values()) {
            builder.part().modelFile(arm)
                .rotationX(side == Direction.UP ? 270 : side == Direction.DOWN ? 90 : 0)
                .rotationY(side.getAxis().isVertical() ? 0 : ((int) side.toYRot() + 180) % 360)
                .addModel().condition(PipeBlock.PROPERTY_BY_DIRECTION.get(side), true).end();
        }
    }

    public static void encasedPipe(DataGenContext<Block, EncasedPressurizedPipeBlock> ctx, RegistrateBlockstateProvider provider) {
        provider.simpleBlock(ctx.getEntry(), provider.models().cubeAll(ctx.getName(), ResourceLocation.withDefaultNamespace("block/polished_andesite")));
    }

    public static void glassPipe(DataGenContext<Block, GlassPressurizedPipeBlock> ctx, RegistrateBlockstateProvider provider) {
        BlockModelBuilder model = metal(provider, ctx.getName()).texture("glass", provider.blockTexture(Blocks.GLASS)).renderType("translucent");
        model.element().from(4, 0, 4).to(12, 16, 12).textureAll("#glass").end();
        model.element().from(3, 0, 3).to(13, 2, 13).textureAll("#iron").end();
        model.element().from(3, 14, 3).to(13, 16, 13).textureAll("#iron").end();
        provider.getVariantBuilder(ctx.getEntry()).forAllStatesExcept(state -> {
            Direction.Axis axis = GlassPressurizedPipeBlock.axis(state);
            return ConfiguredModel.builder().modelFile(model)
                .rotationX(axis == Direction.Axis.Y ? 0 : 90).rotationY(axis == Direction.Axis.X ? 90 : 0).build();
        }, net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED);
    }

    public static void valve(DataGenContext<Block, PressurizedValveBlock> ctx, RegistrateBlockstateProvider provider) {
        BlockModelBuilder closed = valveModel(ctx.getName(), provider, "minecraft:block/red_concrete");
        BlockModelBuilder open = valveModel(ctx.getName() + "_open", provider, "minecraft:block/lime_concrete");
        provider.getVariantBuilder(ctx.getEntry()).forAllStates(state -> {
            Direction.Axis axis = ctx.getEntry().pipeAxis(state);
            return ConfiguredModel.builder().modelFile(state.getValue(PressurizedValveBlock.OPEN) ? open : closed)
                .rotationX(axis == Direction.Axis.Y ? 0 : 90).rotationY(axis == Direction.Axis.X ? 90 : 0).build();
        });
    }

    private static BlockModelBuilder valveModel(String name, RegistrateBlockstateProvider provider, String indicator) {
        BlockModelBuilder model = metal(provider, name).texture("indicator", indicator);
        model.element().from(4, 0, 4).to(12, 16, 12).textureAll("#iron").end();
        model.element().from(2, 5, 2).to(14, 11, 14).textureAll("#indicator").end();
        return model;
    }

    public static void pump(DataGenContext<Block, PressurizedPumpBlock> ctx, RegistrateBlockstateProvider provider) {
        BlockModelBuilder model = metal(provider, ctx.getName());
        model.element().from(4, 0, 4).to(12, 16, 12).textureAll("#iron").end();
        model.element().from(3, 13, 3).to(13, 16, 13).textureAll("#output").end();
        model.element().from(3, 0, 3).to(13, 3, 13).textureAll("#seal").end();
        provider.directionalBlock(ctx.getEntry(), model);
    }

    public static void tank(DataGenContext<Block, PressurizedTankBlock> ctx, RegistrateBlockstateProvider provider) {
        ResourceLocation texture = provider.blockTexture(ctx.getEntry());
        ModelFile model = frame(ctx.getName(), provider, texture);

        if (ctx.getEntry().isCreative())
            provider.simpleBlock(ctx.getEntry(), model);
        else
            connected(ctx.getEntry(), provider, Direction.Axis.Y);
    }

    public static void vessel(DataGenContext<Block, PressurizedVesselBlock> ctx, RegistrateBlockstateProvider provider) {
        frame(ctx.getName(), provider, Atmos.id("block/pressurized_tank"));
        connected(ctx.getEntry(), provider, Direction.Axis.X);
        connected(ctx.getEntry(), provider, Direction.Axis.Z);
    }

    private static void connected(Block block, RegistrateBlockstateProvider provider, Direction.Axis axis) {
        MultiPartBlockStateBuilder builder = provider.getMultipartBuilder(block);

        for (Direction face : Direction.values()) {
            if (face.getAxis() == axis) {
                piece(provider, builder, axis, face, null);
                continue;
            }

            for (Direction other : Direction.values()) {
                if (other.getAxis() != axis && other.getAxis().ordinal() > face.getAxis().ordinal())
                    piece(provider, builder, axis, face, other);
            }
        }
    }

    private static void piece(RegistrateBlockstateProvider provider, MultiPartBlockStateBuilder builder, Direction.Axis axis, Direction face, Direction other) {
        String name = "block/tank/" + face.getName() + (other == null ? "" : "_" + other.getName());
        ModelBuilder<BlockModelBuilder> model = provider.models().withExistingParent(name, ResourceLocation.withDefaultNamespace("block/block"))
            .texture("frame", Atmos.id("block/pressurized_tank"))
            .texture("particle", "#frame");

        float[] from = {0, 0, 0};
        float[] to = {16, 16, 16};
        if (other == null) {
            trim(from, to, face, 4);
        } else {
            trim(from, to, face, 2);
            trim(from, to, other, 2);
            for (int i = 0; i < 3; i++) {
                if (i != axis.ordinal()) {
                    from[i] += .01f;
                    to[i] -= .01f;
                }
            }
        }

        float u = other == null ? 1 : 0;
        var element = model.element().from(from[0], from[1], from[2]).to(to[0], to[1], to[2]);
        for (Direction side : Direction.values()) {
            element.face(side).texture("#frame").uvs(u + .1f, 6, u + .9f, 10).end();
        }

        element.end();
        MultiPartBlockStateBuilder.PartBuilder part = builder.part().modelFile(model).addModel()
            .condition(PipeBlock.PROPERTY_BY_DIRECTION.get(face), false);

        if (other != null)
            part.condition(PipeBlock.PROPERTY_BY_DIRECTION.get(other), false);
        if (axis.isHorizontal())
            part.condition(PressurizedVesselBlock.AXIS, axis);

        part.end();
    }

    private static void trim(float[] from, float[] to, Direction face, int thickness) {
        int index = face.getAxis().ordinal();
        if (face.getAxisDirection() == Direction.AxisDirection.POSITIVE)
            from[index] = 16 - thickness;
        else
            to[index] = thickness;
    }

    private static ModelFile frame(String name, RegistrateBlockstateProvider provider, ResourceLocation texture) {
        ModelBuilder<BlockModelBuilder> model = provider.models().withExistingParent(name, ResourceLocation.withDefaultNamespace("block/block"))
            .texture("frame", texture)
            .texture("particle", "#frame");

        model.element().from(0, 0, 0).to(16, 4, 16).textureAll("#frame").end();
        model.element().from(0, 12, 0).to(16, 16, 16).textureAll("#frame").end();
        for (int x : new int[]{0, 14}) {
            for (int z : new int[]{0, 14}) {
                model.element().from(x, 4, z).to(x + 2, 12, z + 2).textureAll("#frame").end();
            }
        }

        return model;
    }
}
