package com.blorbee.offworld.data;

import com.blorbee.offworld.CreateOffworld;
import com.google.gson.JsonObject;
import com.simibubi.create.foundation.utility.FilesHelper;
import com.tterrag.registrate.providers.ProviderType;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import static com.blorbee.offworld.CreateOffworld.REGISTRATE;

public class CODatagen {
    public static void gatherData(GatherDataEvent event) {
        if (!event.getMods().contains(CreateOffworld.MOD_ID))
            return;

        REGISTRATE.addDataGenerator(ProviderType.LANG, provider -> {
            JsonObject defaults = FilesHelper.loadJsonResource("assets/offworld/lang/default/default.json").getAsJsonObject();
            defaults.entrySet().forEach(entry -> provider.add(entry.getKey(), entry.getValue().getAsString()));
        });
    }
}
