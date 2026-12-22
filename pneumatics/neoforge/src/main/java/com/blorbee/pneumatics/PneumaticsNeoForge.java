package com.blorbee.pneumatics;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(Pneumatics.MOD_ID)
public final class PneumaticsNeoForge {
    public PneumaticsNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Pneumatics.getRegistrate().registerEventListeners(modEventBus);
        Pneumatics.init();

        Pneumatics.LOGGER.info("Registered {} {}", Pneumatics.MOD_ID, modContainer.getModInfo().getVersion());
    }
}
