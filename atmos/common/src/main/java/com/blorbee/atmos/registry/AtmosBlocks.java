package com.blorbee.atmos.registry;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.content.pipe.EncasedPressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.GlassPressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.PressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.PressurizedValveBlock;
import com.blorbee.atmos.content.pipe.PressurizedPumpBlock;
import com.blorbee.atmos.content.tank.PressurizedTankBlock;
import com.blorbee.atmos.content.tank.PressurizedTankItem;
import com.blorbee.atmos.content.tank.PressurizedVesselBlock;
import com.blorbee.atmos.data.AtmosBlockStates;
import com.simibubi.create.api.stress.BlockStressValues;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Blocks;

import static com.blorbee.atmos.Atmos.getRegistrate;

public final class AtmosBlocks {
    public static final BlockEntry<PressurizedTankBlock> PRESSURIZED_TANK = getRegistrate()
        .block("pressurized_tank", properties -> new PressurizedTankBlock(properties, false))
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .properties(p -> p.noOcclusion())
        .blockstate(AtmosBlockStates::tank)
        .item(PressurizedTankItem::new)
        .model((ctx, provider) ->
            provider.withExistingParent(ctx.getName(), Atmos.id("block/pressurized_tank/block_single_window")))
        .build()
        .register();

    public static final BlockEntry<PressurizedTankBlock> CREATIVE_GAS_TANK = getRegistrate()
        .block("creative_gas_tank", properties -> new PressurizedTankBlock(properties, true))
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p
            .strength(-1, 3600000)
            .noLootTable()
            .noOcclusion())
        .blockstate(AtmosBlockStates::tank)
        .item()
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .register();

    public static final BlockEntry<PressurizedVesselBlock> PRESSURIZED_VESSEL = getRegistrate()
        .block("pressurized_vessel", PressurizedVesselBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.noOcclusion())
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(AtmosBlockStates::vessel)
        .item(PressurizedTankItem::new)
        .model((ctx, provider) ->
            provider.blockItem(ctx::getEntry, "/item"))
        .build()
        .register();

    public static final BlockEntry<PressurizedPipeBlock> PRESSURIZED_PIPE = getRegistrate()
        .block("pressurized_pipe", PressurizedPipeBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.noOcclusion())
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(AtmosBlockStates::pipe)
        .item()
        .model((ctx, provider) ->
            provider.blockItem(ctx::getEntry, "/item"))
        .build()
        .register();

    public static final BlockEntry<PressurizedPumpBlock> PRESSURIZED_PUMP = getRegistrate()
        .block("pressurized_pump", PressurizedPumpBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.noOcclusion())
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .onRegister(block ->
            BlockStressValues.IMPACTS.register(block, () -> 4.0))
        .blockstate(AtmosBlockStates::pump)
        .item()
        .model((ctx, provider) ->
            provider.blockItem(ctx::getEntry, "/item"))
        .build()
        .register();

    public static final BlockEntry<GlassPressurizedPipeBlock> GLASS_PRESSURIZED_PIPE = getRegistrate()
        .block("glass_pressurized_pipe", GlassPressurizedPipeBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.noOcclusion())
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(AtmosBlockStates::glassPipe)
        .loot((provider, block) ->
            provider.dropOther(block, PRESSURIZED_PIPE.get()))
        .register();

    public static final BlockEntry<EncasedPressurizedPipeBlock> ENCASED_PRESSURIZED_PIPE = getRegistrate()
        .block("encased_pressurized_pipe", EncasedPressurizedPipeBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(AtmosBlockStates::encasedPipe)
        .loot((provider, block) ->
            provider.dropOther(block, PRESSURIZED_PIPE.get()))
        .register();

    public static final BlockEntry<PressurizedValveBlock> PRESSURIZED_VALVE = getRegistrate()
        .block("pressurized_valve", PressurizedValveBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.noOcclusion())
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(AtmosBlockStates::valve)
        .item()
        .model((ctx, provider) ->
            provider.blockItem(ctx::getEntry, "/item"))
        .build()
        .register();

    public static void register() {}
}
