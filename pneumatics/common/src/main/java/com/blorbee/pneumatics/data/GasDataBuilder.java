package com.blorbee.pneumatics.data;

import com.blorbee.pneumatics.api.gas.Gas;
import com.blorbee.pneumatics.registry.PneumaticsGases;
import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.providers.RegistrateLangProvider;
import net.minecraft.Util;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;

public final class GasDataBuilder {
    private final Map<ResourceKey<Gas>, Integer> colors = new LinkedHashMap<>();

    public ResourceKey<Gas> gas(ResourceLocation id, int color) {
        ResourceKey<Gas> key = ResourceKey.create(PneumaticsGases.REGISTRY, id);
        if (colors.putIfAbsent(key, color) != null)
            throw new IllegalArgumentException("Duplicate gas definition: " + id);
        return key;
    }

    public void register(AbstractRegistrate<?> registrate) {
        registrate.getDataGenInitializer().add(PneumaticsGases.REGISTRY, context ->
            colors.forEach((key, color) -> context.register(key, new Gas(color))));

        registrate.addDataGenerator(ProviderType.LANG, provider -> colors.keySet().forEach(key -> {
            ResourceLocation id = key.location();
            provider.add(Util.makeDescriptionId("gas", id), RegistrateLangProvider.toEnglishName(id.getPath()));
        }));
    }
}
