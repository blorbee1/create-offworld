package com.blorbee.pneumatics.api.gas;

import com.blorbee.pneumatics.registry.PneumaticsDataComponents;
import com.blorbee.pneumatics.registry.PneumaticsGases;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.resources.ResourceLocation;

import net.minecraft.util.GsonHelper;

public record GasSample(Holder<Gas> gas, DataComponentMap components) {
    private static final Codec<Holder<Gas>> GAS = RegistryFixedCodec.create(PneumaticsGases.REGISTRY)
        .validate(holder -> holder.is(PneumaticsGases.MIXED_GAS)
            ? DataResult.error(() -> "Mixed Gas must be flattened before encoding")
            : DataResult.success(holder));

    private static final Codec<DataComponentMap> COMPONENTS = DataComponentMap.makeCodec(
        DataComponentType.PERSISTENT_CODEC.validate(type -> type == PneumaticsDataComponents.COMPOSITION
            ? DataResult.error(() -> "Nested gas composition")
            : DataResult.success(type)));

    public static final Codec<GasSample> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        GAS.fieldOf("id").forGetter(GasSample::gas),
        COMPONENTS.optionalFieldOf("components", DataComponentMap.EMPTY).forGetter(GasSample::components)
    ).apply(instance, GasSample::new));

    public GasSample {
        if (!gas.isBound() || gas.unwrapKey().isEmpty() || gas.is(PneumaticsGases.MIXED_GAS))
            throw new IllegalArgumentException("Expected a registered, non-dynamic gas");
        if (components.has(PneumaticsDataComponents.COMPOSITION) || components.keySet().stream().anyMatch(DataComponentType::isTransient))
            throw new IllegalArgumentException("Gas ingredients require persistent, non-recursive components");

        components = DataComponentMap.builder().addAll(components).build();
    }

    @Override
    public DataComponentMap components() {
        return DataComponentMap.builder().addAll(components).build();
    }

    public ResourceLocation id() {
        return gas.unwrapKey().orElseThrow().location();
    }

    public GasStack stack(int amount) {
        GasStack stack = new GasStack(gas, amount);
        for (var component : components)
            stack.set(component);
        return stack;
    }

    // only needed to order two variants of the same gas
    String variantOrder() {
        var json = COMPONENTS.encodeStart(JsonOps.INSTANCE, components)
            .getOrThrow(message -> new IllegalArgumentException("Cannot order variants of " + id() + ": " + message));
        return GsonHelper.toStableString(json);
    }
}
