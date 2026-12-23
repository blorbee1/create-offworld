package com.blorbee.atmos.data;

import com.blorbee.atmos.api.gas.GasStack;
import com.blorbee.atmos.registry.AtmosDataComponents;
import com.simibubi.create.foundation.utility.CreateLang;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;

public class GasTooltip {
    public static void goggles(GasStack gas, int capacity, double pressure, ObjIntConsumer<LangBuilder> line) {
        line.accept(AtmosLang.translate("gui.goggles.gas_container"), 0);
        if (gas.isEmpty()) {
            line.accept(CreateLang.translate("gui.goggles.fluid_container.capacity")
                .add(amount(capacity).style(ChatFormatting.GOLD))
                .style(ChatFormatting.GRAY), 1);
        } else {
            line.accept(name(gas), 1);
            line.accept(fill(gas, capacity), 1);
            ingredients(gas, ingredient -> line.accept(ingredient, 2));
        }

        line.accept(AtmosLang.translate("gui.goggles.pressure")
            .add(CreateLang.number(pressure).add(AtmosLang.translate("generic.unit.pressure")).style(ChatFormatting.GOLD))
            .style(ChatFormatting.GRAY), 1);
    }

    private static LangBuilder amount(int value) {
        return CreateLang.number(value).add(CreateLang.translate("generic.unit.millibuckets"));
    }

    private static LangBuilder name(GasStack gas) {
        Component name = gas.isEmpty() ? AtmosLang.translateDirect("canister.empty").withStyle(ChatFormatting.GRAY)
            : gas.getGasHolder().value().displayName(gas.getId());
        return AtmosLang.builder().add(name);
    }

    private static LangBuilder fill(GasStack gas, int capacity) {
        return AtmosLang.builder()
            .add(amount(gas.getAmount()).style(ChatFormatting.GOLD))
            .text(ChatFormatting.GRAY, " / ")
            .add(amount(capacity).style(ChatFormatting.DARK_GRAY));
    }

    public static void addContents(List<Component> tooltip, GasStack gas, int capacity) {
        tooltip.add(Component.literal("").append(name(gas).component()));
        tooltip.add(Component.literal("").append(fill(gas, capacity).component()));
        ingredients(gas, line -> tooltip.add(Component.literal("  ").append(line.component())));
    }

    private static void ingredients(GasStack gas, Consumer<LangBuilder> output) {
        var composition = gas.get(AtmosDataComponents.COMPOSITION);
        if (composition != null) {
            BigInteger total = composition.totalWeight();
            composition.weights().forEach((sample, weight) -> {
                String amount = formatAmount(weight.multiply(BigInteger.valueOf(gas.getAmount())), total);
                output.accept(AtmosLang.builder()
                    .add(sample.gas().value().displayName(sample.id()))
                    .space()
                    .add(CreateLang.builder().text(amount)
                        .add(CreateLang.translate("generic.unit.millibuckets")).style(ChatFormatting.GRAY)));
            });
        }
    }

    private static String formatAmount(BigInteger numerator, BigInteger denominator) {
        BigDecimal amount = new BigDecimal(numerator).divide(new BigDecimal(denominator), 3, RoundingMode.HALF_UP);
        return amount.signum() == 0 ? "<0.001" : amount.stripTrailingZeros().toPlainString();
    }
}
