package com.blorbee.pneumatics;

import com.blorbee.pneumatics.api.gas.Gas;
import com.blorbee.pneumatics.data.PneumaticsDatagen;
import com.blorbee.pneumatics.registry.PneumaticsDataComponents;
import com.blorbee.pneumatics.registry.PneumaticsGases;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Pneumatics.MOD_ID)
public final class PneumaticsNeoForge {
    public PneumaticsNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Pneumatics.getRegistrate().registerEventListeners(modEventBus);

        modEventBus.addListener((RegisterEvent event) -> event.register(Registries.DATA_COMPONENT_TYPE,
            Pneumatics.id("composition"), () -> PneumaticsDataComponents.COMPOSITION));

        modEventBus.addListener((DataPackRegistryEvent.NewRegistry event) -> event.dataPackRegistry(PneumaticsGases.REGISTRY, Gas.CODEC, Gas.CODEC));
        modEventBus.addListener(EventPriority.HIGHEST, PneumaticsDatagen::gatherDataHighPriority);

        Pneumatics.init();

        Pneumatics.LOGGER.info("Registered {} {}", Pneumatics.MOD_ID, modContainer.getModInfo().getVersion());
    }
}
