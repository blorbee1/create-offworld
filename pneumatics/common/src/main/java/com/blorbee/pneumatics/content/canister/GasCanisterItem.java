package com.blorbee.pneumatics.content.canister;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.data.PneumaticsLang;
import com.blorbee.pneumatics.registry.PneumaticsDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.List;

import static com.blorbee.pneumatics.content.canister.CanisterContents.CAPACITY;

public final class GasCanisterItem extends Item {
    public GasCanisterItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static GasStack contents(ItemStack stack) {
        CanisterContents contents = stack.get(PneumaticsDataComponents.CANISTER_CONTENTS);
        return contents == null ? GasStack.EMPTY : contents.gas();
    }

    public static int color(ItemStack stack, int layer) {
        if (layer != 1)
            return -1;

        GasStack gas = contents(stack);
        return gas.isEmpty() ? 0xFF43505A : 0xFF000000 | gas.getGasHolder().value().color();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.has(PneumaticsDataComponents.CANISTER_CONTENTS);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * contents(stack).getAmount() / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return color(stack, 1) & 0xFFFFFF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GasStack gas = contents(stack);
        Component name = gas.isEmpty() ? PneumaticsLang.translateDirect("canister.empty")
            : gas.getGasHolder().value().displayName(gas.getId());
        tooltip.add(PneumaticsLang.translateDirect("canister.fill", name, gas.getAmount(), CAPACITY)
            .withStyle(ChatFormatting.GRAY));

        var composition = gas.get(PneumaticsDataComponents.COMPOSITION);
        if (composition != null) {
            BigInteger total = composition.totalWeight();
            composition.weights().forEach((sample, weight) -> {
                String amount = formatAmount(weight.multiply(BigInteger.valueOf(gas.getAmount())), total);
                tooltip.add(PneumaticsLang.translateDirect("canister.ingredient",
                    sample.gas().value().displayName(sample.id()), amount).withStyle(ChatFormatting.GRAY));
            });
        }
    }

    private static String formatAmount(BigInteger numerator, BigInteger denominator) {
        BigDecimal amount = new BigDecimal(numerator).divide(new BigDecimal(denominator), 3, RoundingMode.HALF_UP);
        return amount.signum() == 0 ? "<0.001" : amount.stripTrailingZeros().toPlainString();
    }
}
