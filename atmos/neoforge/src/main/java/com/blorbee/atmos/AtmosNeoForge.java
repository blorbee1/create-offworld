package com.blorbee.atmos;

import com.blorbee.atmos.api.AtmosCapabilities;
import com.blorbee.atmos.api.gas.Gas;
import com.blorbee.atmos.registry.AtmosPartialModels;
import com.blorbee.atmos.client.PressurizedPipeModel;
import com.blorbee.atmos.content.pipe.GasPipeFlows;
import com.blorbee.atmos.data.AtmosDatagen;
import com.blorbee.atmos.data.AtmosLang;
import com.blorbee.atmos.registry.AtmosCreativeTab;
import com.blorbee.atmos.registry.AtmosDataComponents;
import com.blorbee.atmos.registry.AtmosGases;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Atmos.MOD_ID)
public final class AtmosNeoForge {
    public AtmosNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Atmos.getRegistrate().registerEventListeners(modEventBus);

        modEventBus.addListener(AtmosNeoForge::register);
        modEventBus.addListener(AtmosCapabilities::register);

        modEventBus.addListener((DataPackRegistryEvent.NewRegistry event) -> event.dataPackRegistry(AtmosGases.REGISTRY, Gas.CODEC, Gas.CODEC));
        modEventBus.addListener(EventPriority.HIGHEST, AtmosDatagen::gatherDataHighPriority);

        NeoForge.EVENT_BUS.addListener(AtmosNeoForge::finishPipeTick);

        Atmos.init();

        Atmos.LOGGER.info("Registered {} {}", Atmos.MOD_ID, modContainer.getModInfo().getVersion());
    }

    private static void finishPipeTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level)
            GasPipeFlows.finishTick(level);
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.DATA_COMPONENT_TYPE, Atmos.id("composition"), () -> AtmosDataComponents.COMPOSITION);
        event.register(Registries.DATA_COMPONENT_TYPE, Atmos.id("canister_contents"), () -> AtmosDataComponents.CANISTER_CONTENTS);

        if (!ModList.get().isLoaded("offworld"))
            event.register(Registries.CREATIVE_MODE_TAB, Atmos.id("main"), () -> AtmosCreativeTab.create(AtmosLang.itemGroup("")));
    }
}
