package com.blorbee.pneumatics.registry;

import com.blorbee.pneumatics.content.pipe.PressurizedPipeBlock;
import com.blorbee.pneumatics.content.pipe.PressurizedPumpBlock;
import com.blorbee.pneumatics.content.tank.PressurizedTankBlock;
import com.blorbee.pneumatics.content.tank.PressurizedTankItem;
import com.blorbee.pneumatics.content.tank.PressurizedVesselBlock;
import com.blorbee.pneumatics.data.PneumaticsBlockStates;
import com.simibubi.create.api.stress.BlockStressValues;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Blocks;

import static com.blorbee.pneumatics.Pneumatics.getRegistrate;

public final class PneumaticsBlocks {
    public static final BlockEntry<PressurizedTankBlock> PRESSURIZED_TANK = getRegistrate()
        .block("pressurized_tank", properties -> new PressurizedTankBlock(properties, false))
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .properties(p -> p.noOcclusion())
        .blockstate(PneumaticsBlockStates::tank)
        .item(PressurizedTankItem::new)
        .build()
        .register();

    public static final BlockEntry<PressurizedTankBlock> CREATIVE_GAS_TANK = getRegistrate()
        .block("creative_gas_tank", properties -> new PressurizedTankBlock(properties, true))
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p
            .strength(-1, 3600000)
            .noLootTable()
            .noOcclusion())
        .blockstate(PneumaticsBlockStates::tank)
        .item()
        .properties(properties -> properties.rarity(Rarity.EPIC))
        .build()
        .register();

    public static final BlockEntry<PressurizedVesselBlock> PRESSURIZED_VESSEL = getRegistrate()
        .block("pressurized_vessel", PressurizedVesselBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.noOcclusion())
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(PneumaticsBlockStates::vessel)
        .item(PressurizedTankItem::new)
        .build()
        .register();

    public static final BlockEntry<PressurizedPipeBlock> PRESSURIZED_PIPE = getRegistrate()
        .block("pressurized_pipe", PressurizedPipeBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.noOcclusion())
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .blockstate(PneumaticsBlockStates::pipe)
        .simpleItem()
        .register();

    public static final BlockEntry<PressurizedPumpBlock> PRESSURIZED_PUMP = getRegistrate()
        .block("pressurized_pump", PressurizedPumpBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.noOcclusion())
        .tag(BlockTags.MINEABLE_WITH_PICKAXE)
        .onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> 4.0))
        .blockstate(PneumaticsBlockStates::pump)
        .simpleItem()
        .register();

    public static void register() {}
}
