package com.blorbee.atmos.registry;

import com.blorbee.atmos.content.pipe.GlassPressurizedPipeBlockEntity;
import com.blorbee.atmos.content.pipe.GlassPressurizedPipeRenderer;
import com.blorbee.atmos.content.pipe.PressurizedPumpBlockEntity;
import com.blorbee.atmos.content.pipe.PressurizedPumpRenderer;
import com.blorbee.atmos.content.pipe.PressurizedValveBlockEntity;
import com.blorbee.atmos.content.pipe.PressurizedValveRenderer;
import com.blorbee.atmos.content.tank.PressurizedTankBlockEntity;
import com.blorbee.atmos.content.tank.PressurizedTankRenderer;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

import static com.blorbee.atmos.Atmos.getRegistrate;

public final class AtmosBlockEntities {
    public static final BlockEntityEntry<PressurizedTankBlockEntity> PRESSURIZED_TANK = getRegistrate()
        .blockEntity("pressurized_tank", PressurizedTankBlockEntity::new)
        .validBlocks(AtmosBlocks.PRESSURIZED_TANK, AtmosBlocks.CREATIVE_GAS_TANK, AtmosBlocks.PRESSURIZED_VESSEL)
        .renderer(() -> PressurizedTankRenderer::new)
        .register();

    public static final BlockEntityEntry<PressurizedPumpBlockEntity> PRESSURIZED_PUMP = getRegistrate()
        .blockEntity("pressurized_pump", PressurizedPumpBlockEntity::new)
        .validBlocks(AtmosBlocks.PRESSURIZED_PUMP)
        .renderer(() -> PressurizedPumpRenderer::new)
        .register();

    public static final BlockEntityEntry<GlassPressurizedPipeBlockEntity> GLASS_PRESSURIZED_PIPE = getRegistrate()
        .blockEntity("glass_pressurized_pipe", GlassPressurizedPipeBlockEntity::new)
        .validBlocks(AtmosBlocks.GLASS_PRESSURIZED_PIPE)
        .renderer(() -> GlassPressurizedPipeRenderer::new)
        .register();

    public static final BlockEntityEntry<PressurizedValveBlockEntity> PRESSURIZED_VALVE = getRegistrate()
        .blockEntity("pressurized_valve", PressurizedValveBlockEntity::new)
        .validBlocks(AtmosBlocks.PRESSURIZED_VALVE)
        .renderer(() -> PressurizedValveRenderer::new)
        .register();

    public static void register() {}
}
