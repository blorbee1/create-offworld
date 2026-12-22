package com.blorbee.pneumatics.registry;

import com.blorbee.pneumatics.Pneumatics;
import com.blorbee.pneumatics.api.gas.Gas;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.providers.RegistrateTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

public final class PneumaticsTags {
    public static void addGenerators() {
        Gases.addGenerators();
    }

    public static final class Gases {
        public static final TagKey<Gas> OXYGEN = register("c", "oxygen");

        private static void addGenerators() {
            var registrate = Pneumatics.getRegistrate();
            var gasTags = ProviderType.registerDynamicTag("tags/" + Pneumatics.MOD_ID + "/gas", "gases", PneumaticsGases.REGISTRY);

            registrate.getDataGenInitializer().addDependency(gasTags, ProviderType.DYNAMIC);
            registrate.addDataGenerator(gasTags, Gases::generate);
        }

        private static void generate(RegistrateTagsProvider<Gas> provider) {
            provider.addTag(OXYGEN)
                .add(PneumaticsGases.OXYGEN);
        }

        private static TagKey<Gas> register(String id) {
            return TagKey.create(PneumaticsGases.REGISTRY, Pneumatics.id(id));
        }

        private static TagKey<Gas> register(String namespace, String id) {
            return TagKey.create(PneumaticsGases.REGISTRY, ResourceLocation.fromNamespaceAndPath(namespace, id));
        }
    }
}
