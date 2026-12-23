package com.blorbee.atmos.registry;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.api.gas.Gas;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.providers.RegistrateTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

public final class AtmosTags {
    public static void addGenerators() {
        Gases.addGenerators();
    }

    public static final class Gases {
        public static final TagKey<Gas> OXYGEN = register("c", "oxygen");

        private static void addGenerators() {
            var registrate = Atmos.getRegistrate();
            var gasTags = ProviderType.registerDynamicTag("tags/" + Atmos.MOD_ID + "/gas", "gases", AtmosGases.REGISTRY);

            registrate.getDataGenInitializer().addDependency(gasTags, ProviderType.DYNAMIC);
            registrate.addDataGenerator(gasTags, Gases::generate);
        }

        private static void generate(RegistrateTagsProvider<Gas> provider) {
            provider.addTag(OXYGEN)
                .add(AtmosGases.OXYGEN);
        }

        private static TagKey<Gas> register(String id) {
            return TagKey.create(AtmosGases.REGISTRY, Atmos.id(id));
        }

        private static TagKey<Gas> register(String namespace, String id) {
            return TagKey.create(AtmosGases.REGISTRY, ResourceLocation.fromNamespaceAndPath(namespace, id));
        }
    }
}
