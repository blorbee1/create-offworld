package com.blorbee.cosmos;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(Cosmos.MOD_ID)
public final class CosmosNeoForge {
    public CosmosNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Cosmos.getRegistrate().registerEventListeners(modEventBus);
        Cosmos.init();

        Cosmos.LOGGER.info("Registered {} {}", Cosmos.MOD_ID, modContainer.getModInfo().getVersion());
    }
}
