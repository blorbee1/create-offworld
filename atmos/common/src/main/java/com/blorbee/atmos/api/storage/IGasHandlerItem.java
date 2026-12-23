package com.blorbee.atmos.api.storage;

import net.minecraft.world.item.ItemStack;

public interface IGasHandlerItem extends IGasHandler {
    ItemStack getContainer();
}
