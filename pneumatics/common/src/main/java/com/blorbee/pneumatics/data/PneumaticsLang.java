package com.blorbee.pneumatics.data;

import com.blorbee.pneumatics.Pneumatics;
import com.google.gson.JsonObject;
import com.simibubi.create.foundation.utility.FilesHelper;
import com.tterrag.registrate.providers.RegistrateLangProvider;

public final class PneumaticsLang {
    public static void registrateLang(RegistrateLangProvider provider) {
        JsonObject defaults = FilesHelper.loadJsonResource("assets/" + Pneumatics.MOD_ID + "/lang/default/default.json").getAsJsonObject();
        defaults.entrySet().forEach(entry -> provider.add(entry.getKey(), entry.getValue().getAsString()));
    }
}
