package com.blorbee.pneumatics.registry;

import com.blorbee.pneumatics.api.gas.GasComposition;
import com.blorbee.pneumatics.api.storage.StoredGas;
import com.blorbee.pneumatics.content.canister.GasCanisterItem;
import net.minecraft.core.component.DataComponentType;

public final class PneumaticsDataComponents {
    public static final DataComponentType<StoredGas> CANISTER_CONTENTS = DataComponentType.<StoredGas>builder()
        .persistent(StoredGas.codec(GasCanisterItem.CAPACITY))
        .build();

    public static final DataComponentType<GasComposition> COMPOSITION = DataComponentType.<GasComposition>builder()
        .persistent(GasComposition.CODEC)
        .build();
}
