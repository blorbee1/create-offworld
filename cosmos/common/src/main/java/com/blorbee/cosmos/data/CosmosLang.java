package com.blorbee.cosmos.data;

import com.blorbee.cosmos.Cosmos;
import com.google.gson.JsonObject;
import com.simibubi.create.foundation.utility.FilesHelper;
import com.tterrag.registrate.providers.RegistrateLangProvider;

public final class CosmosLang {
    public static void registrateLang(RegistrateLangProvider provider) {
        JsonObject defaults = FilesHelper.loadJsonResource("assets/" + Cosmos.MOD_ID + "/lang/default/default.json").getAsJsonObject();
        defaults.entrySet().forEach(entry -> provider.add(entry.getKey(), entry.getValue().getAsString()));
    }
}
