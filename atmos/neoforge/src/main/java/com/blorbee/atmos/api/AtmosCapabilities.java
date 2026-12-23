package com.blorbee.atmos.api;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.api.storage.IGasHandler;
import com.blorbee.atmos.api.storage.IGasHandlerItem;
import com.blorbee.atmos.content.canister.GasCanisterHandler;
import com.blorbee.atmos.registry.AtmosBlockEntities;
import com.blorbee.atmos.registry.AtmosItems;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class AtmosCapabilities {
    public static final BlockCapability<IGasHandler, Direction> GAS_HANDLER_BLOCK =
        BlockCapability.createSided(Atmos.id("gas_handler"), IGasHandler.class);

    public static final ItemCapability<IGasHandlerItem, Void> GAS_HANDLER_ITEM =
        ItemCapability.createVoid(Atmos.id("gas_handler"), IGasHandlerItem.class);

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(GAS_HANDLER_BLOCK, AtmosBlockEntities.PRESSURIZED_TANK.get(),
            (tank, side) -> tank.getGasHandler());

        event.registerItem(GAS_HANDLER_ITEM, (stack, context) ->
            new GasCanisterHandler(stack), AtmosItems.GAS_CANISTER.get());
    }
}
