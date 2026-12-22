package com.blorbee.pneumatics.api;

import com.blorbee.pneumatics.Pneumatics;
import com.blorbee.pneumatics.api.storage.IGasHandler;
import com.blorbee.pneumatics.api.storage.IGasHandlerItem;
import com.blorbee.pneumatics.content.canister.GasCanisterHandler;
import com.blorbee.pneumatics.registry.PneumaticsBlockEntities;
import com.blorbee.pneumatics.registry.PneumaticsItems;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class PneumaticsCapabilities {
    public static final BlockCapability<IGasHandler, Direction> GAS_HANDLER_BLOCK =
        BlockCapability.createSided(Pneumatics.id("gas_handler"), IGasHandler.class);

    public static final ItemCapability<IGasHandlerItem, Void> GAS_HANDLER_ITEM =
        ItemCapability.createVoid(Pneumatics.id("gas_handler"), IGasHandlerItem.class);

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(GAS_HANDLER_BLOCK, PneumaticsBlockEntities.PRESSURIZED_TANK.get(),
            (tank, side) -> tank.getGasHandler());

        event.registerItem(GAS_HANDLER_ITEM, (stack, context) ->
            new GasCanisterHandler(stack), PneumaticsItems.GAS_CANISTER.get());
    }
}
