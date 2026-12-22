package com.blorbee.pneumatics.registry;

import com.blorbee.pneumatics.api.gas.GasComposition;
import com.blorbee.pneumatics.content.canister.CanisterContents;
import net.minecraft.core.component.DataComponentType;

public final class PneumaticsDataComponents {
    public static final DataComponentType<CanisterContents> CANISTER_CONTENTS = DataComponentType.<CanisterContents>builder()
        .persistent(CanisterContents.CODEC)
        .build();

    public static final DataComponentType<GasComposition> COMPOSITION = DataComponentType.<GasComposition>builder()
        .persistent(GasComposition.CODEC)
        .build();
}
