package com.blorbee.pneumatics;

import com.blorbee.pneumatics.api.gas.Gas;
import com.blorbee.pneumatics.api.gas.GasComponentMergers;
import com.blorbee.pneumatics.api.gas.GasComposition;
import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.api.storage.GasTank;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.math.BigInteger;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static com.blorbee.pneumatics.GasStorageTests.SAMPLE;
import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.EXECUTE;
import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.SIMULATE;
import static com.blorbee.pneumatics.registry.PneumaticsDataComponents.COMPOSITION;
import static com.blorbee.pneumatics.registry.PneumaticsGases.*;

@EventBusSubscriber(modid = Pneumatics.MOD_ID)
@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public final class GasCompositionTests {
    private static final String TEMPLATE = "village/plains/plains_lamp_1";
    private static final ResourceKey<Gas> TRACE = ResourceKey.create(REGISTRY, ResourceLocation.parse("testaddon:trace"));
    private static final DataComponentType<Integer> GRADE = DataComponentType.<Integer>builder().persistent(Codec.INT).build();

    @SubscribeEvent
    public static void registerGrade(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.DATA_COMPONENT_TYPE)) {
            event.register(Registries.DATA_COMPONENT_TYPE, ResourceLocation.parse("testaddon:grade"), () -> GRADE);
            GasComponentMergers.register(GRADE, (a, stored, b, accepted) ->
                Optional.of((a.orElse(0) * stored + b.orElse(0) * accepted) / (stored + accepted)));
        }
    }

    private static GasStack gas(GameTestHelper helper, ResourceKey<Gas> key, int amount) {
        return new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(key), amount);
    }

    private static GasStack mix(GameTestHelper helper, int amount, GasStack... ingredients) {
        var holder = helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(MIXED_GAS);
        return GasStack.mixed(holder, amount, GasComposition.of(ingredients));
    }

    private static GasStack reload(GameTestHelper helper, GasStack stack) {
        var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return GasStack.CODEC.parse(ops, GasStack.CODEC.encodeStart(ops, stack).getOrThrow()).getOrThrow();
    }

    private static int amount(GasComposition.Separation split, ResourceKey<Gas> key) {
        return split.outputs().stream().filter(gas -> gas.is(key)).mapToInt(GasStack::getAmount).sum();
    }

    @GameTest(template = TEMPLATE)
    public static void weightedMix(GameTestHelper helper) {
        GasStack first = mix(helper, 1000, gas(helper, OXYGEN, 300), gas(helper, NITROGEN, 700));
        GasStack second = mix(helper, 1000, gas(helper, OXYGEN, 400), gas(helper, TRACE, 600));
        GasStack combined = GasStack.merge(first, second).orElseThrow();
        var split = GasComposition.separate(combined);
        helper.assertTrue(amount(split, OXYGEN) == 700 && amount(split, NITROGEN) == 700 && amount(split, TRACE) == 600,
            "Expected 700/700/600 mB");
        helper.assertTrue(GasStack.matches(combined, mix(helper, 2000, second, first)), "Flattening changed ratio");
        var quarter = GasComposition.separate(combined.split(500));
        helper.assertTrue(amount(quarter, OXYGEN) == 175 && amount(quarter, NITROGEN) == 175 && amount(quarter, TRACE) == 150,
            "Expected 175/175/150 mB");
        helper.assertTrue(combined.getAmount() == 1500 && combined.is(MIXED_GAS), "Split changed identity");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void tinyTransfers(GameTestHelper helper) {
        GasStack original = mix(helper, 300, gas(helper, AIR, 99), gas(helper, TRACE, 1));
        GasStack source = original.copy();
        GasTank buffer = new GasTank(100);
        int air = 0;
        int trace = 0;
        for (int i = 0; i < 300; i++) {
            GasStack drop = reload(helper, source.split(1));
            helper.assertTrue(buffer.fill(drop, EXECUTE) == 1, "Lost a drop");
            var split = GasComposition.separate(buffer.drain(100, EXECUTE));
            air += amount(split, AIR);
            trace += amount(split, TRACE);
            if (!split.remainder().isEmpty())
                buffer.fill(reload(helper, split.remainder()), EXECUTE);
            helper.assertTrue(air + trace + buffer.getGasInTank(0).getAmount() == i + 1, "Volume changed");
        }
        helper.assertTrue(air == 297 && trace == 3 && buffer.getGasInTank(0).isEmpty(), "Trace imbalance");
        helper.assertTrue(GasStack.matches(original, mix(helper, 300, gas(helper, TRACE, trace), gas(helper, AIR, air))),
            "Recombination expanded Air or changed composition");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void variantsAndCodecs(GameTestHelper helper) {
        GasStack a = gas(helper, OXYGEN, 1);
        GasStack b = a.copy();
        a.set(SAMPLE, 7);
        b.set(SAMPLE, 42);
        GasStack mixed = mix(helper, 4, a, b, a, a);
        a.set(SAMPLE, 99);
        GasStack restored = reload(helper, mixed);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        try {
            GasStack.STREAM_CODEC.encode(buffer, restored);
            restored = GasStack.STREAM_CODEC.decode(buffer);
        } finally {
            buffer.release();
        }
        helper.assertTrue(GasStack.matches(mixed, restored), "Variant round trip failed");
        var outputs = GasComposition.separate(restored).outputs();
        helper.assertTrue(outputs.size() == 2 && outputs.stream().anyMatch(s -> s.get(SAMPLE) == 7 && s.getAmount() == 3)
            && outputs.stream().anyMatch(s -> GasStack.matches(s, b)), "Variant data lost");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void partialAndRefusedMerges(GameTestHelper helper) {
        AtomicInteger changes = new AtomicInteger();
        GasTank tank = new GasTank(400, stack -> true, changes::incrementAndGet);
        GasStack a = mix(helper, 300, gas(helper, OXYGEN, 1));
        GasStack b = mix(helper, 500, gas(helper, NITROGEN, 1));
        a.set(GRADE, 8);
        b.set(SAMPLE, 7);
        tank.fill(a, EXECUTE);
        helper.assertTrue(tank.fill(b, EXECUTE) == 0 && GasStack.matches(a, tank.getGasInTank(0)), "Unknown conflict changed tank");
        b.remove(SAMPLE);
        helper.assertTrue(tank.fill(b, SIMULATE) == 100 && tank.fill(b, SIMULATE) == 100
            && GasStack.matches(a, tank.getGasInTank(0)) && changes.get() == 1, "Simulation changed tank");
        helper.assertTrue(tank.fill(b, EXECUTE) == 100 && changes.get() == 2 && b.getAmount() == 500, "Partial fill failed");
        GasStack stored = tank.getGasInTank(0);
        helper.assertTrue(stored.get(GRADE) == 6, "Addon merger used offered volume");
        stored.remove(GRADE);
        var split = GasComposition.separate(stored);
        helper.assertTrue(amount(split, OXYGEN) == 300 && amount(split, NITROGEN) == 100, "Wrong accepted ratio");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void canonicalRatios(GameTestHelper helper) {
        GasStack a = mix(helper, 100, gas(helper, OXYGEN, 25), gas(helper, NITROGEN, 75));
        GasStack b = mix(helper, 100, gas(helper, NITROGEN, 2), gas(helper, OXYGEN, 1), gas(helper, NITROGEN, 1));
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var encoded = GasStack.CODEC.encodeStart(ops, a).getOrThrow();
        helper.assertTrue(GasStack.matches(a, b) && a.get(COMPOSITION).totalWeight().intValueExact() == 4,
            "Equivalent ratios not normalized");
        helper.assertTrue(encoded.toString().equals(GasStack.CODEC.encodeStart(ops, b).getOrThrow().toString()),
            "Composition ordering depends on input order");
        encoded.getAsJsonObject().remove("components");
        helper.assertTrue(GasStack.CODEC.parse(ops, encoded).error().isPresent(), "Accepted undefined Mixed Gas");
        var parts = GasComposition.CODEC.encodeStart(ops, a.get(COMPOSITION)).getOrThrow().getAsJsonArray();
        parts.get(0).getAsJsonObject().getAsJsonObject("sample").addProperty("id", "pneumatics:mixed_gas");
        helper.assertTrue(GasComposition.CODEC.parse(ops, parts).error().isPresent(), "Accepted recursive ingredient");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void precisionLimits(GameTestHelper helper) {
        GasStack a = mix(helper, 1, gas(helper, AIR, 1), gas(helper, TRACE, 1));
        var samples = a.get(COMPOSITION).weights().keySet().iterator();
        var first = samples.next();
        var second = samples.next();
        var large = new GasComposition(Map.of(first, BigInteger.ONE.shiftLeft(255), second, BigInteger.ONE));
        a.set(COMPOSITION, large);
        helper.assertTrue(GasStack.matches(a, reload(helper, a)), "Large integer lost precision");
        GasStack b = mix(helper, 1, gas(helper, NITROGEN, 1));
        helper.assertTrue(!GasStack.canMerge(a, b) && a.get(COMPOSITION).equals(large), "Overflow rounded a ratio");
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var json = GasComposition.CODEC.encodeStart(ops, large).getOrThrow().getAsJsonArray();
        json.get(0).getAsJsonObject().addProperty("weight", "0");
        helper.assertTrue(GasComposition.CODEC.parse(ops, json).error().isPresent(), "Zero weight accepted");
        helper.succeed();
    }
}
