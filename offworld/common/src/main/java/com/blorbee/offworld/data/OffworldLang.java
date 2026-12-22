package com.blorbee.offworld.data;

import com.blorbee.offworld.Offworld;
import com.google.gson.JsonObject;
import com.simibubi.create.foundation.utility.FilesHelper;
import com.tterrag.registrate.providers.RegistrateLangProvider;

public final class OffworldLang {
    public static void registrateLang(RegistrateLangProvider provider) {
        JsonObject defaults = FilesHelper.loadJsonResource("assets/" + Offworld.MOD_ID + "/lang/default/default.json").getAsJsonObject();
        defaults.entrySet().forEach(entry -> provider.add(entry.getKey(), entry.getValue().getAsString()));
    }
}
