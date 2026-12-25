package com.blorbee.atmos.content.canister;

import com.blorbee.atmos.api.gas.GasStack;
import com.blorbee.atmos.api.storage.StoredGas;
import com.blorbee.atmos.data.GasTooltip;
import com.blorbee.atmos.registry.AtmosDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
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
        StoredGas contents = stack.get(AtmosDataComponents.CANISTER_CONTENTS);
        return contents == null ? GasStack.EMPTY : contents.gas();
    }

    public static int color(ItemStack stack, int layer) {
        if (layer != 1)
            return -1;

        GasStack gas = contents(stack);
        if (gas.isEmpty())
            return 0xFF43505A;

        float fill = (float) gas.getAmount() / CAPACITY;
        int color = 0xFF000000 | gas.getGasHolder().value().color();

        return FastColor.ARGB32.lerp(.55f + fill * .45f, 0xFF354451, color);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return stack.has(AtmosDataComponents.CANISTER_CONTENTS);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int amount = contents(stack).getAmount();
        return amount == 0 ? 0 : Math.max(1, Math.round(13f * amount / CAPACITY));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        GasStack gas = contents(stack);
        return gas.isEmpty() ? 0x43505A : gas.getGasHolder().value().color();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GasTooltip.addContents(tooltip, contents(stack), CAPACITY);
    }
}
