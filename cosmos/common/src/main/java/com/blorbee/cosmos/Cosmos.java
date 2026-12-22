package com.blorbee.cosmos;

import com.blorbee.cosmos.data.CosmosLang;
import com.blorbee.pneumatics.registry.PneumaticsCreativeTab;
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

public final class Cosmos {
    public static final String MOD_ID = "offworld_cosmos";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final NonNullSupplier<CreateRegistrate> REGISTRATE = NonNullSupplier.lazy(() ->
        CreateRegistrate.create(MOD_ID).defaultCreativeTab((ResourceKey<CreativeModeTab>) null));

    public static void init() {
        PneumaticsCreativeTab.registerSection(PneumaticsCreativeTab.Order.COSMOS, MOD_ID, CosmosLang.section(),
            0xAA000000, 0xFFFFE68A, 0xFFD9A34F);

        getRegistrate().addDataGenerator(ProviderType.LANG, CosmosLang::registrateLang);
        getRegistrate().setTooltipModifierFactory(item ->
            new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                .andThen(TooltipModifier.mapNull(KineticStats.create(item))));
    }

    public static CreateRegistrate getRegistrate() {
        return REGISTRATE.get();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Cosmos.MOD_ID, path);
    }
}
