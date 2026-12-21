package com.blorbee.pneumatics.data;

import com.blorbee.pneumatics.CreatePneumatics;
import com.google.gson.JsonObject;
import com.simibubi.create.foundation.utility.FilesHelper;
import com.tterrag.registrate.providers.ProviderType;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import static com.blorbee.pneumatics.CreatePneumatics.REGISTRATE;

public class CPDatagen {
    public static void gatherData(GatherDataEvent event) {
        if (!event.getMods().contains(CreatePneumatics.MOD_ID))
            return;

        REGISTRATE.addDataGenerator(ProviderType.LANG, provider -> {
            JsonObject defaults = FilesHelper.loadJsonResource("assets/pneumatics/lang/default/default.json").getAsJsonObject();
            defaults.entrySet().forEach(entry -> provider.add(entry.getKey(), entry.getValue().getAsString()));
        });
    }
}
