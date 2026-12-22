package com.blorbee.pneumatics;

import com.blorbee.pneumatics.api.gas.GasComponentMergers;
import com.blorbee.pneumatics.api.gas.GasComposition;
import com.blorbee.pneumatics.data.PneumaticsLang;
import com.blorbee.pneumatics.registry.PneumaticsBlockEntities;
import com.blorbee.pneumatics.registry.PneumaticsBlocks;
import com.blorbee.pneumatics.registry.PneumaticsCreativeTab;
import com.blorbee.pneumatics.registry.PneumaticsDataComponents;
import com.blorbee.pneumatics.registry.PneumaticsGases;
import com.blorbee.pneumatics.registry.PneumaticsItems;
import com.mojang.logging.LogUtils;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import org.slf4j.Logger;

public final class Pneumatics {
    public static final String MOD_ID = "pneumatics";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final NonNullSupplier<CreateRegistrate> REGISTRATE = NonNullSupplier.lazy(() ->
        CreateRegistrate.create(MOD_ID).defaultCreativeTab((ResourceKey<CreativeModeTab>) null));

    public static void init() {
        PneumaticsCreativeTab.registerSection(PneumaticsCreativeTab.Order.PNEUMATICS, MOD_ID, PneumaticsLang.section(),
            0xAA000000, 0xFFFFE68A, 0xFFD9A34F);

        PneumaticsGases.register();
        GasComponentMergers.register(PneumaticsDataComponents.COMPOSITION, GasComposition::merge);
        getRegistrate().addDataGenerator(ProviderType.LANG, PneumaticsLang::registrateLang);

        getRegistrate().setTooltipModifierFactory(item ->
            new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                .andThen(TooltipModifier.mapNull(KineticStats.create(item))));

        PneumaticsItems.register();
        PneumaticsBlocks.register();
        PneumaticsBlockEntities.register();
    }

    public static CreateRegistrate getRegistrate() {
        return REGISTRATE.get();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Pneumatics.MOD_ID, path);
    }
}
