package com.blorbee.pneumatics.data;

import com.blorbee.pneumatics.Pneumatics;
import com.google.gson.JsonObject;
import com.simibubi.create.foundation.utility.FilesHelper;
import com.tterrag.registrate.providers.RegistrateLangProvider;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class PneumaticsLang {
    public static LangBuilder builder() {
        return new LangBuilder(Pneumatics.MOD_ID);
    }

    public static LangBuilder translate(String key, Object... args) {
        return builder().translate(key, args);
    }

    public static MutableComponent translateDirect(String key, Object... args) {
        return translate(key, args).component();
    }

    public static MutableComponent itemGroup(String suffix) {
        return Component.translatable("itemGroup." + Pneumatics.MOD_ID + suffix);
    }

    public static MutableComponent section() {
        return Component.translatable("itemGroup.section." + Pneumatics.MOD_ID);
    }

    public static void registrateLang(RegistrateLangProvider provider) {
        JsonObject defaults = FilesHelper.loadJsonResource("assets/" + Pneumatics.MOD_ID + "/lang/default/default.json").getAsJsonObject();
        defaults.entrySet().forEach(entry -> provider.add(entry.getKey(), entry.getValue().getAsString()));
    }
}
