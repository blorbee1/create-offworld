package com.blorbee.offworld;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(Offworld.MOD_ID)
public final class OffworldNeoForge {
    public OffworldNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Offworld.getRegistrate().registerEventListeners(modEventBus);
        Offworld.init();

        Offworld.LOGGER.info("Registered {} {}", Offworld.MOD_ID, modContainer.getModInfo().getVersion());
    }
}
