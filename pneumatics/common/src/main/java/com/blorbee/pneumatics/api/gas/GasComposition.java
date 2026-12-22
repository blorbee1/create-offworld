package com.blorbee.pneumatics.api.gas;

import com.blorbee.pneumatics.registry.PneumaticsDataComponents;
import com.blorbee.pneumatics.registry.PneumaticsGases;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record GasComposition(Map<GasSample, BigInteger> weights) {
    public static final int MAX_SAMPLES = 64;
    public static final int MAX_BITS = 256;

    private static final Codec<BigInteger> WEIGHT = Codec.STRING.comapFlatMap(value -> {
        if (!value.matches("[1-9][0-9]{0,77}"))
            return DataResult.error(() -> "Expected a positive decimal gas weight");

        BigInteger weight = new BigInteger(value);
        return weight.bitLength() <= MAX_BITS ? DataResult.success(weight) : DataResult.error(() -> "Gas weight exceeds 256 bits");
    }, BigInteger::toString);

    private record Part(GasSample sample, BigInteger weight) {
        private static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GasSample.CODEC.fieldOf("sample").forGetter(Part::sample),
            WEIGHT.fieldOf("weight").forGetter(Part::weight)
        ).apply(instance, Part::new));
    }

    public static final Codec<GasComposition> CODEC = Part.CODEC.listOf(1, MAX_SAMPLES).comapFlatMap(parts -> {
        Map<GasSample, BigInteger> weights = new HashMap<>();
        for (Part part : parts)
            weights.merge(part.sample, part.weight, BigInteger::add);

        try {
            return DataResult.success(new GasComposition(weights));
        } catch (IllegalArgumentException exception) {
            return DataResult.error(exception::getMessage);
        }
    }, composition -> composition.weights.entrySet().stream()
        .map(e -> new Part(e.getKey(), e.getValue())).toList());

    public GasComposition {
        if (weights.isEmpty() || weights.size() > MAX_SAMPLES)
            throw new IllegalArgumentException("Expected 1 to " + MAX_SAMPLES + " gas samples");
        if (weights.values().stream().anyMatch(weight -> weight.signum() <= 0))
            throw new IllegalArgumentException("Gas weights must be positive");

        BigInteger divisor = weights.values().stream().reduce(BigInteger.ZERO, BigInteger::gcd);
        Map<GasSample, BigInteger> normalized = new LinkedHashMap<>();
        weights.entrySet().stream()
            .sorted(Map.Entry.comparingByKey(Comparator.comparing(GasSample::id).thenComparing(GasSample::variantOrder)))
            .forEach(entry -> normalized.put(entry.getKey(), entry.getValue().divide(divisor)));

        if (normalized.values().stream().reduce(BigInteger.ZERO, BigInteger::add).bitLength() > MAX_BITS)
            throw new IllegalArgumentException("Reduced gas weight total exceeds 256 bits");
        weights = Collections.unmodifiableMap(normalized);
    }

    public BigInteger totalWeight() {
        return weights.values().stream().reduce(BigInteger.ZERO, BigInteger::add);
    }

    /** flatten inputs using a shared denominator without rounding individual amounts. */
    public static GasComposition of(GasStack... inputs) {
        Map<GasSample, BigInteger> result = new HashMap<>();
        BigInteger denominator = BigInteger.ONE;

        for (GasStack input : inputs) {
            if (input.isEmpty())
                throw new IllegalArgumentException("Cannot mix an empty stack");

            BigInteger amount = BigInteger.valueOf(input.getAmount());
            if (!input.is(PneumaticsGases.MIXED_GAS)) {
                result.merge(new GasSample(input.getGasHolder(), input.getComponents()), amount.multiply(denominator), BigInteger::add);
                continue;
            }

            if (input.getComponents().size() != 1)
                throw new IllegalArgumentException("Flattening would discard mixed stack components");

            GasComposition nested = input.get(PneumaticsDataComponents.COMPOSITION);
            BigInteger total = nested.totalWeight();
            BigInteger factor = total.divide(total.gcd(denominator));
            denominator = denominator.multiply(factor);

            result.replaceAll((sample, weight) -> weight.multiply(factor));
            nested.accumulate(result, amount.multiply(denominator.divide(total)));
        }

        return new GasComposition(result);
    }

    private void accumulate(Map<GasSample, BigInteger> result, BigInteger scale) {
        weights.forEach((sample, weight) -> result.merge(sample, weight.multiply(scale), BigInteger::add));
    }

    public static Optional<GasComposition> merge(Optional<GasComposition> left, int stored, Optional<GasComposition> right, int accepted) {
        if (left.isEmpty() || right.isEmpty())
            return Optional.empty();

        GasComposition first = left.get();
        GasComposition second = right.get();
        Map<GasSample, BigInteger> result = new HashMap<>();

        first.accumulate(result, second.totalWeight().multiply(BigInteger.valueOf(stored)));
        second.accumulate(result, first.totalWeight().multiply(BigInteger.valueOf(accepted)));

        try {
            return Optional.of(new GasComposition(result));
        } catch (IllegalArgumentException limit) {
            return Optional.empty();
        }
    }

    public record Separation(List<GasStack> outputs, GasStack remainder) {}

    /** separates only complete ratio batches, the rest are unchanged */
    public static Separation separate(GasStack input) {
        if (!input.is(PneumaticsGases.MIXED_GAS) || input.getComponents().size() != 1)
            throw new IllegalArgumentException("Expected Mixed Gas with only a composition");

        GasComposition composition = input.get(PneumaticsDataComponents.COMPOSITION);
        BigInteger[] batches = BigInteger.valueOf(input.getAmount()).divideAndRemainder(composition.totalWeight());
        List<GasStack> outputs = new ArrayList<>();
        if (batches[0].signum() > 0)
            composition.weights.forEach((sample, weight) -> outputs.add(sample.stack(weight.multiply(batches[0]).intValueExact())));

        return new Separation(List.copyOf(outputs), input.copyWithAmount(batches[1].intValueExact()));
    }
}
