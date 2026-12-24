package com.blorbee.atmos.data;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.content.pipe.EncasedPressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.GlassPressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.PressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.PressurizedPumpBlock;
import com.blorbee.atmos.content.pipe.PressurizedValveBlock;
import com.blorbee.atmos.content.tank.PressurizedTankBlock;
import com.blorbee.atmos.content.tank.PressurizedVesselBlock;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder.PartBuilder;

public final class AtmosBlockStates {
    private static ModelFile model(RegistrateBlockstateProvider provider, String path) {
        return provider.models().getExistingFile(Atmos.id("block/" + path));
    }

    public static void pipe(DataGenContext<Block, PressurizedPipeBlock> ctx, RegistrateBlockstateProvider provider) {
        MultiPartBlockStateBuilder builder = provider.getMultipartBuilder(ctx.getEntry());

        pipePlane(builder, provider, Axis.X, Direction.SOUTH, Direction.NORTH, Direction.UP, Direction.DOWN);
        pipePlane(builder, provider, Axis.Y, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH);
        pipePlane(builder, provider, Axis.Z, Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN);
    }

    private static void pipePlane(MultiPartBlockStateBuilder builder, RegistrateBlockstateProvider provider, Axis axis,
                                  Direction left, Direction right, Direction up, Direction down) {
        Direction[] directions = {left, right, up, down};
        String[] tiles = {"core", "l", "r", "lr", "u", "lu", "ru", "", "d", "ld", "rd", "", "ud"};

        for (int mask = 0; mask < tiles.length; mask++) {
            if (tiles[mask].isEmpty())
                continue;

            String path = "pressurized_pipe/" + tiles[mask] + "_" + axis.getName();
            PartBuilder part = builder.part().modelFile(model(provider, path)).addModel();
            for (int i = 0; i < directions.length; i++)
                part.condition(PipeBlock.PROPERTY_BY_DIRECTION.get(directions[i]), (mask & (1 << i)) != 0);

            part.end();
        }
    }

    public static void encasedPipe(DataGenContext<Block, EncasedPressurizedPipeBlock> ctx, RegistrateBlockstateProvider provider) {
        provider.simpleBlock(ctx.getEntry(), provider.models().cubeAll(ctx.getName(), ResourceLocation.withDefaultNamespace("block/polished_andesite")));
    }

    public static void glassPipe(DataGenContext<Block, GlassPressurizedPipeBlock> ctx, RegistrateBlockstateProvider provider) {
        ModelFile window = model(provider, "pressurized_pipe/window");
        provider.getVariantBuilder(ctx.getEntry()).forAllStatesExcept(state -> {
            Axis axis = GlassPressurizedPipeBlock.axis(state);
            return ConfiguredModel.builder().modelFile(window)
                .rotationX(axis == Axis.Y ? 0 : 90).rotationY(axis == Axis.X ? 90 : 0).build();
        }, BlockStateProperties.WATERLOGGED);
    }

    public static void valve(DataGenContext<Block, PressurizedValveBlock> ctx, RegistrateBlockstateProvider provider) {
        provider.getVariantBuilder(ctx.getEntry()).forAllStatesExcept(state -> {
            Direction facing = state.getValue(PressurizedValveBlock.FACING);
            Axis pipe = ctx.getEntry().pipeAxis(state);

            boolean horizontal = pipe == Axis.Y || facing.getAxis() == Axis.Y;
            String orientation = horizontal ? "horizontal" : "vertical";
            String dial = state.getValue(PressurizedValveBlock.OPEN) ? "open" : "closed";

            int x = facing == Direction.UP ? 90 : facing == Direction.DOWN ? 270 : 0;
            int y = facing.getAxis() == Axis.Y ? (pipe == Axis.X ? 90 : 0) : (int) facing.toYRot();
            return ConfiguredModel.builder()
                .modelFile(model(provider, "pressurized_valve/block_" + orientation + "_" + dial))
                .rotationX(x).rotationY(y).build();
        }, BlockStateProperties.WATERLOGGED);
    }

    public static void pump(DataGenContext<Block, PressurizedPumpBlock> ctx, RegistrateBlockstateProvider provider) {
        provider.directionalBlock(ctx.getEntry(), model(provider, "pressurized_pump/block"));
    }

    public static void tank(DataGenContext<Block, PressurizedTankBlock> ctx, RegistrateBlockstateProvider provider) {
        if (ctx.getEntry().isCreative()) {
            ModelFile creative = provider.models().withExistingParent(ctx.getName(), Atmos.id("block/pressurized_tank/block_single_window"))
                .texture("0", Atmos.id("block/creative_pressurized_tank"))
                .texture("particle", Atmos.id("block/particle/creative_pressurized_tank"));
            provider.simpleBlock(ctx.getEntry(), creative);
        } else {
            connected(ctx.getEntry(), provider, Axis.Y);
        }
    }

    public static void vessel(DataGenContext<Block, PressurizedVesselBlock> ctx, RegistrateBlockstateProvider provider) {
        connected(ctx.getEntry(), provider, Axis.X);
        connected(ctx.getEntry(), provider, Axis.Z);
    }

    private static Direction rotate(Direction side, Axis axis) {
        if (axis == Axis.Y)
            return side;

        Direction turned = switch (side) {
            case UP -> Direction.NORTH;
            case DOWN -> Direction.SOUTH;
            case NORTH -> Direction.DOWN;
            case SOUTH -> Direction.UP;
            default -> side;
        };

        return axis == Axis.X && turned.getAxis().isHorizontal() ? turned.getClockWise() : turned;
    }

    private static PartBuilder section(MultiPartBlockStateBuilder builder, RegistrateBlockstateProvider provider, Axis axis, String name, boolean opposite) {
        int y = axis == Axis.X ? 90 : 0;
        int x = axis == Axis.Y ? 0 : 90;

        if (opposite) {
            if (axis == Axis.Y)
                y = 180;
            else {
                x = 270;
                y += 180;
            }
        }

        PartBuilder part = builder.part().modelFile(model(provider, "pressurized_tank/" + name))
            .rotationX(x).rotationY(y).addModel();

        if (axis != Axis.Y)
            part.condition(PressurizedVesselBlock.AXIS, axis);

        return part;
    }

    private static void joined(PartBuilder part, Axis axis, Direction direction, boolean value) {
        part.condition(PipeBlock.PROPERTY_BY_DIRECTION.get(rotate(direction, axis)), value);
    }

    private static void edge(PartBuilder part, Axis axis, Direction low, int index) {
        joined(part, axis, low, index != 0);
        joined(part, axis, low.getOpposite(), index != 2);
    }

    private static void connected(Block block, RegistrateBlockstateProvider provider, Axis axis) {
        MultiPartBlockStateBuilder builder = provider.getMultipartBuilder(block);
        for (String tier : new String[]{"single", "top", "middle", "bottom"}) {
            boolean down = tier.equals("top") || tier.equals("middle");
            boolean up = tier.equals("bottom") || tier.equals("middle");

            for (boolean window : new boolean[]{false, true}) {
                String name = "block_" + tier + (window ? "_window" : "");
                PartBuilder part = section(builder, provider, axis, name, false);
                for (Direction side : Direction.Plane.HORIZONTAL)
                    joined(part, axis, side, false);

                joined(part, axis, Direction.DOWN, down);
                joined(part, axis, Direction.UP, up);
                part.condition(PressurizedTankBlock.WINDOW, window).end();
            }

            for (Direction side : Direction.Plane.HORIZONTAL) {
                boolean opposite = side == Direction.SOUTH || side == Direction.WEST;
                String panel = side.getAxis() == Axis.X ? "east" : "north";

                for (int i = 0; i < 3; i++) {
                    String name = "wall/" + panel + "/" + tier + "_" + i;
                    for (boolean window : new boolean[]{false, true}) {
                        for (boolean wide : new boolean[]{false, true}) {
                            if (wide && (!window || i == 1))
                                continue;

                            boolean glass = window && (!wide || i == 1);
                            PartBuilder part = section(builder, provider, axis, name + (glass ? "_window" : "_plain"), opposite);

                            joined(part, axis, side, false);
                            edge(part, axis, side.getClockWise(), i);

                            joined(part, axis, Direction.DOWN, down);
                            joined(part, axis, Direction.UP, up);

                            part.condition(PressurizedTankBlock.WINDOW, window);
                            if (i != 1 && window)
                                part.condition(PressurizedTankBlock.WIDE, wide);

                            part.end();
                        }
                    }
                }
            }
        }

        for (Direction end : new Direction[]{Direction.UP, Direction.DOWN}) {
            for (int x = 0; x < 3; x++) {
                for (int z = 0; z < 3; z++) {
                    String name = "cap/" + end.getName() + "_" + x + z;
                    boolean corner = x != 1 && z != 1;
                    for (boolean wide : new boolean[]{true, false}) {
                        if (!wide && !corner)
                            continue;

                        PartBuilder part = section(builder, provider, axis, name + (wide ? "" : "_small"), false);

                        joined(part, axis, end, false);
                        edge(part, axis, Direction.WEST, x);
                        edge(part, axis, Direction.NORTH, z);

                        if (corner)
                            part.condition(PressurizedTankBlock.WIDE, wide);

                        part.end();
                    }
                }
            }
        }
    }
}
