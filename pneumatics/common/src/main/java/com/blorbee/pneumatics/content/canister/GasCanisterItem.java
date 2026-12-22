package com.blorbee.pneumatics.content.canister;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.api.storage.StoredGas;
import com.blorbee.pneumatics.data.GasTooltip;
import com.blorbee.pneumatics.registry.PneumaticsDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class GasCanisterItem extends Item {
    public static final int CAPACITY = 1000;

    public GasCanisterItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static GasStack contents(ItemStack stack) {
        StoredGas contents = stack.get(PneumaticsDataComponents.CANISTER_CONTENTS);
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
        GasTooltip.addContents(tooltip, contents(stack), CAPACITY);
    }
}
