package com.blorbee.atmos.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AtmosCreativeTab {
    public enum Order {
        OFFWORLD,
        COSMOS,
        ATMOS
    }

    public record Section(String namespace, Component title, ResourceLocation sprite, int background, int primaryColor, int secondaryColor) {}

    private static final Map<Order, Section> SECTIONS = new EnumMap<>(Order.class);
    private static CreativeModeTab main;

    public static synchronized void registerSection(Order order, String namespace, Component title, int background, int primaryColor, int secondaryColor) {
        ResourceLocation sprite = ResourceLocation.fromNamespaceAndPath(namespace, "banner");
        SECTIONS.put(order, new Section(namespace, title, sprite, background, primaryColor, secondaryColor));
    }

    public static boolean isBanner(ResourceLocation sprite) {
        return sprite.getPath().equals("banner") && SECTIONS.values().stream().anyMatch(section -> section.sprite().equals(sprite));
    }

    public static CreativeModeTab create(Component title) {
        main = CreativeModeTab.builder()
            .title(title)
            .icon(AtmosItems.GAS_CANISTER::asStack)
            .displayItems((parameters, output) -> {
                output.accept(AtmosItems.GAS_CANISTER.asStack());
                output.accept(AtmosBlocks.PRESSURIZED_TANK.asStack());
                output.accept(AtmosBlocks.PRESSURIZED_VESSEL.asStack());
                output.accept(AtmosBlocks.PRESSURIZED_PIPE.asStack());
                output.accept(AtmosBlocks.PRESSURIZED_PUMP.asStack());
                output.accept(AtmosBlocks.PRESSURIZED_VALVE.asStack());
                output.accept(AtmosBlocks.CREATIVE_GAS_TANK.asStack());
            })
            .build();

        return main;
    }

    public static Map<Integer, Section> layout(CreativeModeTab tab, List<ItemStack> items) {
        if (tab != main)
            return Map.of();

        Map<Integer, Section> banners = new LinkedHashMap<>();
        Map<String, List<ItemStack>> groups = new LinkedHashMap<>();
        for (ItemStack stack : items)
            groups.computeIfAbsent(namespace(stack), key -> new ArrayList<>()).add(stack);

        items.clear();
        for (Section section : SECTIONS.values()) {
            List<ItemStack> group = groups.remove(section.namespace());
            if (group == null)
                continue;

            int padding = (9 - items.size() % 9) % 9;
            items.addAll(Collections.nCopies(padding, ItemStack.EMPTY));
            banners.put(items.size() / 9, section);
            items.addAll(Collections.nCopies(9, ItemStack.EMPTY));
            items.addAll(group);
        }

        groups.values().forEach(items::addAll);
        return banners;
    }

    private static String namespace(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
    }
}
