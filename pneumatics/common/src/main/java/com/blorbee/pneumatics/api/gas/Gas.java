package com.blorbee.pneumatics.api.gas;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;
import java.util.stream.Collectors;

public record Gas(int color) {
    public static final Codec<Gas> CODEC = Codec.STRING.comapFlatMap(
        value -> value.matches("#[0-9a-fA-F]{6}")
            ? DataResult.success(new Gas(Integer.parseInt(value.substring(1), 16)))
            : DataResult.error(() -> "Expected gas color #RRGGBB, got " + value),
        Gas::hexColor
    ).fieldOf("color").codec();

    public Gas {
        if (color < 0 || color > 0xFFFFFF)
            throw new IllegalArgumentException("Gas color must be a 24-bit RGB value");
    }

    public String hexColor() {
        return "#%06X".formatted(color);
    }

    public Component displayName(ResourceLocation id) {
        String fallback = Arrays.stream(id.getPath().split("[_./-]+"))
            .filter(word -> !word.isEmpty())
            .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
            .collect(Collectors.joining(" "));
        return Component.translatableWithFallback(Util.makeDescriptionId("gas", id),
            fallback.isEmpty() ? id.toString() : fallback).withColor(color);
    }
}
