package com.blorbee.cosmos;

import com.blorbee.cosmos.data.CosmosDatagen;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(Cosmos.MOD_ID)
public final class CosmosNeoForge {
    public CosmosNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Cosmos.getRegistrate().registerEventListeners(modEventBus);
        modEventBus.addListener(EventPriority.HIGHEST, CosmosDatagen::gatherDataHighPriority);
        Cosmos.init();

        Cosmos.LOGGER.info("Registered {} {}", Cosmos.MOD_ID, modContainer.getModInfo().getVersion());
    }
}
