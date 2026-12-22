package com.blorbee.offworld;

import com.blorbee.offworld.data.OffworldDatagen;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(Offworld.MOD_ID)
public final class OffworldNeoForge {
    public OffworldNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Offworld.getRegistrate().registerEventListeners(modEventBus);
        modEventBus.addListener(EventPriority.HIGHEST, OffworldDatagen::gatherDataHighPriority);
        Offworld.init();

        Offworld.LOGGER.info("Registered {} {}", Offworld.MOD_ID, modContainer.getModInfo().getVersion());
    }
}
