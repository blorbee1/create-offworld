package com.blorbee.pneumatics.api.gas;

import com.blorbee.pneumatics.registry.PneumaticsDataComponents;
import com.blorbee.pneumatics.registry.PneumaticsGases;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Optional;

public final class GasStack implements DataComponentHolder {
    public static final GasStack EMPTY = new GasStack();

    private static final Codec<GasStack> NON_EMPTY = RecordCodecBuilder.<GasStack>create(instance -> instance.group(
        RegistryFixedCodec.create(PneumaticsGases.REGISTRY).fieldOf("id").forGetter(GasStack::getGasHolder),
        ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(GasStack::getAmount),
        DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY)
            .forGetter(stack -> stack.components.asPatch())
    ).apply(instance, GasStack::new)).validate(stack -> stack.validComposition()
        ? DataResult.success(stack) : DataResult.error(() -> "Only Mixed Gas can have a composition"));

    public static final Codec<GasStack> CODEC = ExtraCodecs.optionalEmptyMap(NON_EMPTY)
        .xmap(value -> value.orElse(EMPTY), stack -> stack.isEmpty() ? Optional.empty() : Optional.of(stack));

    public static final StreamCodec<RegistryFriendlyByteBuf, GasStack> STREAM_CODEC = new StreamCodec<>() {
        private static final StreamCodec<RegistryFriendlyByteBuf, Holder<Gas>> GAS = ByteBufCodecs.holderRegistry(PneumaticsGases.REGISTRY);

        @Override
        public @NotNull GasStack decode(RegistryFriendlyByteBuf buffer) {
            int amount = buffer.readVarInt();
            if (amount < 0)
                throw new DecoderException("Negative gas amount: " + amount);
            if (amount == 0)
                return EMPTY;

            GasStack stack = new GasStack(GAS.decode(buffer), amount, DataComponentPatch.STREAM_CODEC.decode(buffer));
            if (!stack.validComposition())
                throw new DecoderException("Gas composition does not match its ID");

            return stack;
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buffer, GasStack stack) {
            buffer.writeVarInt(stack.amount);
            if (!stack.isEmpty()) {
                GAS.encode(buffer, stack.getGasHolder());
                DataComponentPatch.STREAM_CODEC.encode(buffer, stack.components.asPatch());
            }
        }
    };

    private final Holder<Gas> gas;
    private final PatchedDataComponentMap components;
    private int amount;

    private GasStack() {
        gas = null;
        components = new PatchedDataComponentMap(DataComponentMap.EMPTY);
    }

    public GasStack(Holder<Gas> gas, int amount) {
        this(gas, amount, DataComponentPatch.EMPTY);
        if (!validComposition())
            throw new IllegalArgumentException("Use GasStack.mixed to supply a composition");
    }

    public static GasStack mixed(Holder<Gas> gas, int amount, GasComposition composition) {
        if (!gas.is(PneumaticsGases.MIXED_GAS))
            throw new IllegalArgumentException("Expected Mixed Gas");

        return new GasStack(gas, amount, DataComponentPatch.builder()
            .set(PneumaticsDataComponents.COMPOSITION, Objects.requireNonNull(composition))
            .build());
    }

    private boolean validComposition() {
        return is(PneumaticsGases.MIXED_GAS) == components.has(PneumaticsDataComponents.COMPOSITION);
    }

    private GasStack(Holder<Gas> gas, int amount, DataComponentPatch patch) {
        if (!gas.isBound() || gas.unwrapKey().filter(key -> key.isFor(PneumaticsGases.REGISTRY)).isEmpty())
            throw new IllegalArgumentException("Expected a registered gas");
        if (amount <= 0)
            throw new IllegalArgumentException("Expected a positive gas amount");

        this.gas = gas;
        this.amount = amount;
        components = PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, patch);
    }

    public boolean isEmpty() {
        return amount == 0;
    }

    public int getAmount() {
        return amount;
    }

    private void requireGas() {
        if (isEmpty())
            throw new IllegalStateException("Empty gas stack has no gas");
    }

    public Holder<Gas> getGasHolder() {
        requireGas();
        return gas;
    }

    public ResourceLocation getId() {
        return getGasHolder().unwrapKey().orElseThrow().location();
    }

    public boolean is(ResourceKey<Gas> key) {
        return !isEmpty() && gas.is(key);
    }

    public boolean is(ResourceLocation id) {
        return !isEmpty() && gas.is(id);
    }

    public boolean is(TagKey<Gas> tag) {
        return !isEmpty() && gas.is(tag);
    }

    @Override
    public DataComponentMap getComponents() {
        return isEmpty() ? DataComponentMap.EMPTY : components.copy();
    }

    @Override
    public <T> T get(DataComponentType<? extends T> type) {
        return isEmpty() ? null : components.get(type);
    }

    public <T> void set(DataComponentType<T> type, T value) {
        requireGas();
        if (type == PneumaticsDataComponents.COMPOSITION && !is(PneumaticsGases.MIXED_GAS))
            throw new IllegalArgumentException("Only Mixed Gas can hold a composition");
        components.set(type, Objects.requireNonNull(value));
    }

    <T> void set(TypedDataComponent<T> component) {
        set(component.type(), component.value());
    }

    public <T> void remove(DataComponentType<T> type) {
        requireGas();
        if (type == PneumaticsDataComponents.COMPOSITION && is(PneumaticsGases.MIXED_GAS))
            throw new IllegalArgumentException("Mixed Gas requires a composition");
        components.remove(type);
    }

    public GasStack copy() {
        return copyWithAmount(amount);
    }

    public GasStack copyWithAmount(int amount) {
        checkAmount(amount);
        if (isEmpty() || amount == 0)
            return EMPTY;
        return new GasStack(gas, amount, components.asPatch());
    }

    public GasStack split(int requested) {
        checkAmount(requested);
        GasStack result = copyWithAmount(Math.min(amount, requested));
        shrink(result.amount);
        return result;
    }

    public void grow(int extra) {
        checkAmount(extra);
        if (extra == 0)
            return;
        requireGas();
        amount = Math.addExact(amount, extra);
    }

    public void shrink(int removed) {
        checkAmount(removed);
        amount = Math.max(0, amount - removed);
    }

    private static void checkAmount(int amount) {
        if (amount < 0)
            throw new IllegalArgumentException("Negative gas amount: " + amount);
    }

    public static boolean isSameGas(GasStack first, GasStack second) {
        return first.isEmpty() ? second.isEmpty() : second.is(first.getId());
    }

    public static boolean isSameGasSameComponents(GasStack first, GasStack second) {
        return isSameGas(first, second) && (first.isEmpty() || first.components.equals(second.components));
    }

    public static boolean matches(GasStack first, GasStack second) {
        return first.amount == second.amount && isSameGasSameComponents(first, second);
    }

    public static boolean canMerge(GasStack first, GasStack second) {
        return merge(first, second).isPresent();
    }

    public static Optional<GasStack> merge(GasStack first, GasStack second) {
        return GasComponentMergers.merge(first, second);
    }
}
