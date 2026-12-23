package com.blorbee.atmos;

import com.blorbee.atmos.api.gas.GasComponentMergers;
import com.blorbee.atmos.api.gas.GasComposition;
import com.blorbee.atmos.data.AtmosLang;
import com.blorbee.atmos.registry.AtmosBlockEntities;
import com.blorbee.atmos.registry.AtmosBlocks;
import com.blorbee.atmos.registry.AtmosCreativeTab;
import com.blorbee.atmos.registry.AtmosDataComponents;
import com.blorbee.atmos.registry.AtmosGases;
import com.blorbee.atmos.registry.AtmosItems;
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

public final class Atmos {
    public static final String MOD_ID = "atmos";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final NonNullSupplier<CreateRegistrate> REGISTRATE = NonNullSupplier.lazy(() ->
        CreateRegistrate.create(MOD_ID).defaultCreativeTab((ResourceKey<CreativeModeTab>) null));

    public static void init() {
        AtmosCreativeTab.registerSection(AtmosCreativeTab.Order.ATMOS, MOD_ID, AtmosLang.section(),
            0xAA000000, 0xFFFFE68A, 0xFFD9A34F);

        AtmosGases.register();
        GasComponentMergers.register(AtmosDataComponents.COMPOSITION, GasComposition::merge);
        getRegistrate().addDataGenerator(ProviderType.LANG, AtmosLang::registrateLang);

        getRegistrate().setTooltipModifierFactory(item ->
            new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                .andThen(TooltipModifier.mapNull(KineticStats.create(item))));

        AtmosItems.register();
        AtmosBlocks.register();
        AtmosBlockEntities.register();
    }

    public static CreateRegistrate getRegistrate() {
        return REGISTRATE.get();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Atmos.MOD_ID, path);
    }
}
