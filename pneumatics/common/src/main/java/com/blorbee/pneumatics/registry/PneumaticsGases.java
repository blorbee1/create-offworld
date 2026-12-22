package com.blorbee.pneumatics.registry;

import com.blorbee.pneumatics.Pneumatics;
import com.blorbee.pneumatics.api.gas.Gas;
import com.blorbee.pneumatics.data.GasDataBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public final class PneumaticsGases {
    public static final ResourceKey<Registry<Gas>> REGISTRY = ResourceKey.createRegistryKey(Pneumatics.id("gas"));

    private static final GasDataBuilder BUILDER = new GasDataBuilder();

    public static final ResourceKey<Gas> AIR = BUILDER.gas(Pneumatics.id("air"), 0xBCE8FF);
    public static final ResourceKey<Gas> OXYGEN = BUILDER.gas(Pneumatics.id("oxygen"), 0x59C7FF);
    public static final ResourceKey<Gas> NITROGEN = BUILDER.gas(Pneumatics.id("nitrogen"), 0xA59BFF);
    public static final ResourceKey<Gas> CARBON_DIOXIDE = BUILDER.gas(Pneumatics.id("carbon_dioxide"), 0xB0B7BF);
    public static final ResourceKey<Gas> ENRICHED_AIR = BUILDER.gas(Pneumatics.id("enriched_air"), 0x64E5BF);
    public static final ResourceKey<Gas> MIXED_GAS = BUILDER.gas(Pneumatics.id("mixed_gas"), 0xE5BD87);

    public static void register() {
        BUILDER.register(Pneumatics.getRegistrate());
    }
}
