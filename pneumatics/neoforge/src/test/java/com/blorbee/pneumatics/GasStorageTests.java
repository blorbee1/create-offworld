package com.blorbee.pneumatics;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.api.storage.GasTank;
import com.blorbee.pneumatics.registry.PneumaticsGases;
import com.blorbee.pneumatics.registry.PneumaticsTags;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.concurrent.atomic.AtomicInteger;

import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.EXECUTE;
import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.SIMULATE;

@EventBusSubscriber(modid = Pneumatics.MOD_ID)
@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public final class GasStorageTests {
    private static final String TEMPLATE = "village/plains/plains_lamp_1";
    private static final DataComponentType<Integer> SAMPLE = DataComponentType.<Integer>builder()
        .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();

    @SubscribeEvent
    public static void registerSample(RegisterEvent event) {
        event.register(Registries.DATA_COMPONENT_TYPE, ResourceLocation.fromNamespaceAndPath("testaddon", "sample"), () -> SAMPLE);
    }

    private static GasStack oxygen(GameTestHelper helper) {
        var gases = helper.getLevel().registryAccess().registryOrThrow(PneumaticsGases.REGISTRY);
        GasStack stack = new GasStack(gases.getHolderOrThrow(PneumaticsGases.OXYGEN), 300);
        stack.set(SAMPLE, 42);
        return stack;
    }

    @GameTest(template = TEMPLATE)
    public static void codecs(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var ops = access.createSerializationContext(JsonOps.INSTANCE);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), access, ConnectionType.NEOFORGE);
        try {
            for (GasStack stack : new GasStack[]{oxygen(helper), GasStack.EMPTY}) {
                var json = GasStack.CODEC.encodeStart(ops, stack).getOrThrow();
                var loaded = GasStack.CODEC.parse(ops, json).getOrThrow();
                helper.assertTrue(GasStack.matches(stack, loaded), "Persistent round trip changed gas");
                var nbtOps = access.createSerializationContext(NbtOps.INSTANCE);
                var tag = GasStack.CODEC.encodeStart(nbtOps, stack).getOrThrow();
                helper.assertTrue(GasStack.matches(stack, GasStack.CODEC.parse(nbtOps, tag).getOrThrow()), "NBT round trip failed");

                GasStack.STREAM_CODEC.encode(buffer, stack);
                var decoded = GasStack.STREAM_CODEC.decode(buffer);
                helper.assertTrue(GasStack.matches(stack, decoded) && !buffer.isReadable(), "Network round trip failed");

                if (!stack.isEmpty()) {
                    json.getAsJsonObject().addProperty("amount", -1);
                    helper.assertTrue(GasStack.CODEC.parse(ops, json).error().isPresent(), "Accepted negative mB");
                    json.getAsJsonObject().addProperty("amount", 1);
                    json.getAsJsonObject().addProperty("id", "testaddon:missing");
                    helper.assertTrue(GasStack.CODEC.parse(ops, json).error().isPresent(), "Accepted missing gas");
                }
            }
            buffer.writeVarInt(-1);
            expectFailure(DecoderException.class, () -> GasStack.STREAM_CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void identityAndAmounts(GameTestHelper helper) {
        GasStack stack = oxygen(helper);
        helper.assertTrue(stack.is(PneumaticsTags.Gases.OXYGEN) && stack.is(Pneumatics.id("oxygen")), "ID or tag mismatch");
        GasStack split = stack.split(100);
        helper.assertTrue(stack.getAmount() == 200 && split.getAmount() == 100, "Split lost gas");
        helper.assertTrue(GasStack.canMerge(stack, split) && !GasStack.matches(stack, split), "Amount comparison failed");
        split.set(SAMPLE, 8);
        helper.assertTrue(stack.get(SAMPLE) == 42 && GasStack.isSameGas(stack, split) && !GasStack.canMerge(stack, split), "Component isolation failed");
        GasStack copy = stack.copy();
        copy.remove(SAMPLE);
        helper.assertTrue(!GasStack.isSameGasSameComponents(stack, copy), "Missing component matched");
        stack.grow(50);
        helper.assertTrue(stack.split(500).getAmount() == 250 && stack.isEmpty(), "Overdraw failed");
        expectFailure(IllegalStateException.class, () -> GasStack.EMPTY.set(SAMPLE, 1));
        expectFailure(IllegalStateException.class, () -> GasStack.EMPTY.grow(1));
        expectFailure(IllegalArgumentException.class, () -> new GasStack(copy.getGasHolder(), 0));
        expectFailure(IllegalArgumentException.class, () -> copy.shrink(-1));
        expectFailure(IllegalArgumentException.class, () -> copy.split(-1));
        expectFailure(ArithmeticException.class, () -> copy.grow(Integer.MAX_VALUE));
        helper.assertTrue(copy.getAmount() == 200 && GasStack.EMPTY.isEmpty(), "Invalid operation mutated stack");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void transfers(GameTestHelper helper) {
        GasStack input = oxygen(helper);
        var gases = helper.getLevel().registryAccess().registryOrThrow(PneumaticsGases.REGISTRY);
        GasStack nitrogen = new GasStack(gases.getHolderOrThrow(PneumaticsGases.NITROGEN), 100);
        AtomicInteger changes = new AtomicInteger();
        GasTank tank = new GasTank(500, stack -> true, changes::incrementAndGet);
        helper.assertTrue(tank.fill(input, SIMULATE) == 300 && tank.fill(input, SIMULATE) == 300
            && tank.getGasInTank(0).isEmpty() && changes.get() == 0, "Simulation mutated storage");
        helper.assertTrue(tank.fill(input, EXECUTE) == 300 && changes.get() == 1, "Initial fill failed");
        GasStack view = tank.getGasInTank(0);
        view.shrink(50);
        view.remove(SAMPLE);
        helper.assertTrue(GasStack.matches(tank.getGasInTank(0), input), "Exposed tank contents");
        helper.assertTrue(tank.fill(nitrogen, EXECUTE) == 0 && tank.drain(nitrogen, EXECUTE).isEmpty()
            && tank.fill(view, EXECUTE) == 0 && tank.drain(view, EXECUTE).isEmpty(), "Incompatible gas accepted");
        helper.assertTrue(tank.fill(input, SIMULATE) == 200 && tank.fill(input, EXECUTE) == 200
            && tank.fill(input, EXECUTE) == 0 && changes.get() == 2, "Partial fill failed");
        helper.assertTrue(GasStack.matches(input, tank.drain(input, SIMULATE)) && changes.get() == 2, "Drain simulation failed");
        helper.assertTrue(GasStack.matches(input, tank.drain(input, EXECUTE)) && input.getAmount() == 300, "Requested drain failed");
        helper.assertTrue(tank.drain(-1, EXECUTE).isEmpty() && tank.drain(0, EXECUTE).isEmpty(), "Invalid drain");
        helper.assertTrue(GasStack.matches(input.copyWithAmount(200), tank.drain(Integer.MAX_VALUE, EXECUTE))
            && changes.get() == 4 && tank.getGasInTank(0).isEmpty(), "Remainder or notification mismatch");
        helper.assertTrue(tank.fill(nitrogen, EXECUTE) == 100, "Empty tank retained previous ID");
        GasTank filtered = new GasTank(100, gas -> gas.is(PneumaticsGases.OXYGEN), changes::incrementAndGet);
        helper.assertTrue(filtered.fill(nitrogen, EXECUTE) == 0 && changes.get() == 5, "Filter failed");
        expectFailure(IndexOutOfBoundsException.class, () -> tank.getGasInTank(1));
        expectFailure(IllegalArgumentException.class, () -> new GasTank(0));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void capacityAndConflicts(GameTestHelper helper) {
        GasStack input = oxygen(helper);
        GasTank tank = new GasTank(Integer.MAX_VALUE);
        tank.fill(input.copyWithAmount(Integer.MAX_VALUE - 1), EXECUTE);
        input.set(SAMPLE, 7);
        helper.assertTrue(tank.fill(input, SIMULATE) == 0 && tank.fill(input, EXECUTE) == 0
            && tank.drain(input, EXECUTE).isEmpty(), "Conflicting component accepted");
        input.set(SAMPLE, 42);
        helper.assertTrue(tank.fill(input, SIMULATE) == 1 && tank.fill(input, EXECUTE) == 1, "Capacity overflow");
        input.remove(SAMPLE);
        helper.assertTrue(GasStack.matches(tank.getGasInTank(0), oxygen(helper).copyWithAmount(Integer.MAX_VALUE)),
            "Caller mutation changed stored gas");
        helper.succeed();
    }

    private static void expectFailure(Class<? extends RuntimeException> type, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException exception) {
            if (type.isInstance(exception))
                return;
            throw exception;
        }
        throw new IllegalStateException("Expected " + type.getSimpleName());
    }
}
