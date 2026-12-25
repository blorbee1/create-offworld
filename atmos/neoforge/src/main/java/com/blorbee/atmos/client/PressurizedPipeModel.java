package com.blorbee.atmos.client;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.content.pipe.EncasedPressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.GlassPressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.PressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.PressurizedPumpBlock;
import com.blorbee.atmos.content.pipe.PressurizedValveBlock;
import com.blorbee.atmos.content.tank.PressurizedTankBlock;
import com.blorbee.atmos.registry.AtmosBlocks;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class PressurizedPipeModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<List<BakedModel>> ATTACHMENTS = new ModelProperty<>();
    private static final ModelResourceLocation CASING = location("casing");
    private static final ChunkRenderTypeSet SOLID = ChunkRenderTypeSet.of(RenderType.solid());
    private static final ChunkRenderTypeSet GLASS = ChunkRenderTypeSet.of(RenderType.solid(), RenderType.translucent());

    private record Arm(BakedModel connection, BakedModel connector, BakedModel rim, BakedModel drain) {}

    private final Map<Direction, Arm> arms;
    private final BakedModel casing;

    private PressurizedPipeModel(BakedModel core, Map<Direction, Arm> arms, BakedModel casing) {
        super(core);
        this.arms = arms;
        this.casing = casing;
    }

    private static ModelResourceLocation location(String path) {
        return ModelResourceLocation.standalone(Atmos.id("block/pressurized_pipe/" + path));
    }

    private static ModelResourceLocation location(String part, Direction direction) {
        return location(part + "/" + direction.getName());
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(CASING);
        for (Direction direction : Direction.values()) {
            for (String part : List.of("connection", "rim_connector", "rim", "drain")) {
                event.register(location(part, direction));
            }
        }
    }

    public static void wrapModels(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        Map<Direction, Arm> arms = new EnumMap<>(Direction.class);

        for (Direction direction : Direction.values()) {
            arms.put(direction, new Arm(models.get(location("connection", direction)),
                models.get(location("rim_connector", direction)), models.get(location("rim", direction)),
                models.get(location("drain", direction))));
        }

        for (Block block : List.of(AtmosBlocks.PRESSURIZED_PIPE.get(), AtmosBlocks.GLASS_PRESSURIZED_PIPE.get(), AtmosBlocks.PRESSURIZED_PUMP.get(),
            AtmosBlocks.PRESSURIZED_VALVE.get())) {
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                models.computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                    (key, core) -> new PressurizedPipeModel(core, arms, models.get(CASING)));
            }
        }
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        if (state.getBlock() instanceof GlassPressurizedPipeBlock)
            return GLASS;
        return state.getBlock() instanceof PressurizedPipeBlock ? SOLID : super.getRenderTypes(state, random, data);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        ModelData core = super.getModelData(level, pos, state, data);
        return core.derive().with(ATTACHMENTS, attachments(state, level, pos)).build();
    }

    private List<BakedModel> attachments(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        if (!(state.getBlock() instanceof PressurizedPipeBlock pipeBlock))
            return tankDrains(state, level, pos);

        List<BakedModel> parts = new ArrayList<>();
        // The full-length glass window includes the pipe's end plates.
        boolean glass = pipeBlock instanceof GlassPressurizedPipeBlock;
        int connections = 0;
        for (Direction side : Direction.values()) {
            if (!pipeBlock.isOpenAt(state, side))
                continue;

            connections++;
            Arm arm = arms.get(side);

            if (level == null) {
                if (!glass)
                    parts.add(arm.connection());
                continue;
            }

            BlockState neighbor = level.getBlockState(pos.relative(side));
            Block block = neighbor.getBlock();
            // Only the regular pipe carries the lip at a glass joint.
            if (block instanceof PressurizedPipeBlock pipe && !(pipe instanceof EncasedPressurizedPipeBlock)
                && pipe.isOpenAt(neighbor, side.getOpposite()) && (glass || !(pipe instanceof GlassPressurizedPipeBlock))) {
                if (!glass)
                    parts.add(arm.connection());
                continue;
            }

            if (!glass)
                parts.add(arm.connector());
            if (block instanceof PressurizedPumpBlock || block instanceof PressurizedValveBlock)
                continue;

            parts.add(neighbor.isAir() || block instanceof PressurizedPipeBlock ? arm.rim() : arm.drain());
        }

        if (connections >= 3) {
            for (Direction.Axis axis : Direction.Axis.values()) {
                int axial = 0;
                for (Direction side : Direction.values()) {
                    if (side.getAxis() == axis && state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)))
                        axial++;
                }

                if (connections - axial > 2) {
                    parts.add(casing);
                    break;
                }
            }
        }

        return parts;
    }

    private List<BakedModel> tankDrains(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        if (level == null)
            return List.of();

        Direction.Axis axis = state.getBlock() instanceof PressurizedValveBlock valve ? valve.pipeAxis(state) : state.getValue(PressurizedPumpBlock.FACING).getAxis();
        List<BakedModel> drains = new ArrayList<>(2);

        for (Direction side : Direction.values()) {
            if (side.getAxis() == axis && level.getBlockState(pos.relative(side)).getBlock() instanceof PressurizedTankBlock)
                drains.add(arms.get(side).drain());
        }

        return drains;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        List<BakedQuad> quads = super.getQuads(state, side, random, data, layer);
        if (state == null)
            return quads;

        List<BakedModel> parts = data.get(ATTACHMENTS);
        boolean glass = state.getBlock() instanceof GlassPressurizedPipeBlock;
        boolean pipe = state.getBlock() instanceof PressurizedPipeBlock && !glass;
        if (!pipe && !glass && (parts == null || parts.isEmpty()))
            return quads;

        if (parts == null)
            parts = attachments(state, null, null);

        List<BakedQuad> result = new ArrayList<>();
        if (glass) {
            if (layer == RenderType.translucent())
                return quads;
            if (layer == null)
                result.addAll(quads);
        } else if (!pipe) {
            result.addAll(quads);
        } else if (!parts.contains(casing)) {
            for (BakedQuad quad : quads) {
                if (!state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(quad.getDirection())))
                    result.add(quad);
            }
        }

        for (BakedModel part : parts) {
            result.addAll(part.getQuads(state, side, random, data, layer));
        }

        return result;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return getQuads(state, side, random, ModelData.EMPTY, null);
    }
}
