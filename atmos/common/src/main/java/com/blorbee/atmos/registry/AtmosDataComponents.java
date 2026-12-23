package com.blorbee.atmos.registry;

import com.blorbee.atmos.api.gas.GasComposition;
import com.blorbee.atmos.api.storage.StoredGas;
import com.blorbee.atmos.content.canister.GasCanisterItem;
import net.minecraft.core.component.DataComponentType;

public final class AtmosDataComponents {
    public static final DataComponentType<StoredGas> CANISTER_CONTENTS = DataComponentType.<StoredGas>builder()
        .persistent(StoredGas.codec(GasCanisterItem.CAPACITY))
        .build();

    public static final DataComponentType<GasComposition> COMPOSITION = DataComponentType.<GasComposition>builder()
        .persistent(GasComposition.CODEC)
        .build();
}
