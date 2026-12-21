package com.blorbee.cosmos.data;

import com.blorbee.cosmos.CreateCosmos;
import com.google.gson.JsonObject;
import com.simibubi.create.foundation.utility.FilesHelper;
import com.tterrag.registrate.providers.ProviderType;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import static com.blorbee.cosmos.CreateCosmos.REGISTRATE;

public class CCDatagen {
    public static void gatherData(GatherDataEvent event) {
        if (!event.getMods().contains(CreateCosmos.MOD_ID))
            return;

        REGISTRATE.addDataGenerator(ProviderType.LANG, provider -> {
            JsonObject defaults = FilesHelper.loadJsonResource("assets/offworld_cosmos/lang/default/default.json").getAsJsonObject();
            defaults.entrySet().forEach(entry -> provider.add(entry.getKey(), entry.getValue().getAsString()));
        });
    }
}
