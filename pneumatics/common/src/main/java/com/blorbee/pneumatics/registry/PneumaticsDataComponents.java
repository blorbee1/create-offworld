package com.blorbee.pneumatics.registry;

import com.blorbee.pneumatics.api.gas.GasComposition;
import net.minecraft.core.component.DataComponentType;

public final class PneumaticsDataComponents {
    public static final DataComponentType<GasComposition> COMPOSITION = DataComponentType.<GasComposition>builder()
        .persistent(GasComposition.CODEC)
        .build();
}
