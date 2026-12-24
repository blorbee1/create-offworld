package com.blorbee.atmos;

import com.blorbee.atmos.client.PressurizedPipeModel;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(value = Atmos.MOD_ID, dist = Dist.CLIENT)
public final class AtmosNeoForgeClient {
    public AtmosNeoForgeClient(IEventBus modEventBus, ModContainer container) {
        modEventBus.addListener(PressurizedPipeModel::registerModels);
        modEventBus.addListener(PressurizedPipeModel::wrapModels);

        AtmosClient.init();
    }
}
