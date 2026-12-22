package com.blorbee.pneumatics.registry;

import com.blorbee.pneumatics.content.tank.PressurizedTankBlockEntity;
import com.blorbee.pneumatics.content.tank.PressurizedTankRenderer;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

import static com.blorbee.pneumatics.Pneumatics.getRegistrate;

public final class PneumaticsBlockEntities {
    public static final BlockEntityEntry<PressurizedTankBlockEntity> PRESSURIZED_TANK = getRegistrate()
        .blockEntity("pressurized_tank", PressurizedTankBlockEntity::new)
        .validBlocks(PneumaticsBlocks.PRESSURIZED_TANK, PneumaticsBlocks.CREATIVE_GAS_TANK, PneumaticsBlocks.PRESSURIZED_VESSEL)
        .renderer(() -> PressurizedTankRenderer::new)
        .register();

    public static void register() {}
}
