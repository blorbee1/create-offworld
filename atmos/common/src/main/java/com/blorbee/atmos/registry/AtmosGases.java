package com.blorbee.atmos.registry;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.api.gas.Gas;
import com.blorbee.atmos.data.GasDataBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public final class AtmosGases {
    public static final ResourceKey<Registry<Gas>> REGISTRY = ResourceKey.createRegistryKey(Atmos.id("gas"));

    private static final GasDataBuilder BUILDER = new GasDataBuilder();

    public static final ResourceKey<Gas> AIR = BUILDER.gas(Atmos.id("air"), 0xBCE8FF);
    public static final ResourceKey<Gas> OXYGEN = BUILDER.gas(Atmos.id("oxygen"), 0x59C7FF);
    public static final ResourceKey<Gas> NITROGEN = BUILDER.gas(Atmos.id("nitrogen"), 0xA59BFF);
    public static final ResourceKey<Gas> CARBON_DIOXIDE = BUILDER.gas(Atmos.id("carbon_dioxide"), 0xB0B7BF);
    public static final ResourceKey<Gas> ENRICHED_AIR = BUILDER.gas(Atmos.id("enriched_air"), 0x64E5BF);
    public static final ResourceKey<Gas> MIXED_GAS = BUILDER.gas(Atmos.id("mixed_gas"), 0xE5BD87);

    public static void register() {
        BUILDER.register(Atmos.getRegistrate());
    }
}
