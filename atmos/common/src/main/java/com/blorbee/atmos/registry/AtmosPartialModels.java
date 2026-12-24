package com.blorbee.atmos.registry;

import com.blorbee.atmos.Atmos;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;

public final class AtmosPartialModels {
    public static final PartialModel PUMP_COG = PartialModel.of(Atmos.id("block/pressurized_pump/cog"));
    public static final PartialModel VALVE_POINTER = PartialModel.of(Atmos.id("block/pressurized_valve/pointer"));

    public static void register() {}
}
