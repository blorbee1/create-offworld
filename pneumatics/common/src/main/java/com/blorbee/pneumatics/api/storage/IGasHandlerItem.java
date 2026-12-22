package com.blorbee.pneumatics.api.storage;

import net.minecraft.world.item.ItemStack;

public interface IGasHandlerItem extends IGasHandler {
    ItemStack getContainer();
}
