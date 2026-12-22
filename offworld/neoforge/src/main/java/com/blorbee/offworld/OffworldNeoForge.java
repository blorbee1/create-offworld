package com.blorbee.offworld;

import com.blorbee.offworld.data.OffworldDatagen;
import com.blorbee.offworld.data.OffworldLang;
import com.blorbee.pneumatics.registry.PneumaticsCreativeTab;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Offworld.MOD_ID)
public final class OffworldNeoForge {
    public OffworldNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Offworld.getRegistrate().registerEventListeners(modEventBus);
        modEventBus.addListener(OffworldNeoForge::registerCreativeTabs);
        modEventBus.addListener(EventPriority.HIGHEST, OffworldDatagen::gatherDataHighPriority);
        Offworld.init();

        Offworld.LOGGER.info("Registered {} {}", Offworld.MOD_ID, modContainer.getModInfo().getVersion());
    }

    private static void registerCreativeTabs(RegisterEvent event) {
        event.register(Registries.CREATIVE_MODE_TAB, Offworld.id("main"), () -> PneumaticsCreativeTab.create(OffworldLang.itemGroup("")));

        event.register(Registries.CREATIVE_MODE_TAB, Offworld.id("building_blocks"), () -> CreativeModeTab.builder()
            .title(OffworldLang.itemGroup(".building_blocks"))
            .icon(Items.IRON_BLOCK::getDefaultInstance) // TODO: replace with real item
            .build());
    }
}
