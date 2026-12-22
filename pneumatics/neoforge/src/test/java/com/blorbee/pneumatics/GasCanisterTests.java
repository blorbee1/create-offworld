package com.blorbee.pneumatics;

import com.blorbee.pneumatics.api.gas.GasComposition;
import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.content.canister.GasCanisterItem;
import com.blorbee.pneumatics.registry.PneumaticsBlocks;
import com.blorbee.pneumatics.registry.PneumaticsCreativeTab;
import com.blorbee.pneumatics.registry.PneumaticsDataComponents;
import com.blorbee.pneumatics.registry.PneumaticsItems;
import io.netty.buffer.Unpooled;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.ArrayList;
import java.util.Optional;

import static com.blorbee.pneumatics.api.PneumaticsCapabilities.GAS_HANDLER_ITEM;
import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.EXECUTE;
import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.SIMULATE;
import static com.blorbee.pneumatics.registry.PneumaticsGases.*;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public final class GasCanisterTests {
    private static final String TEMPLATE = "village/plains/plains_lamp_1";

    @GameTest(template = TEMPLATE)
    public static void capabilityAndCopies(GameTestHelper helper) {
        var gases = helper.getLevel().registryAccess().registryOrThrow(REGISTRY);
        ItemStack item = PneumaticsItems.GAS_CANISTER.asStack();
        var handler = item.getCapability(GAS_HANDLER_ITEM);
        var second = item.getCapability(GAS_HANDLER_ITEM);
        GasStack oxygen = new GasStack(gases.getHolderOrThrow(OXYGEN), 1500);
        helper.assertTrue(item.getMaxStackSize() == 1 && handler.getTankCapacity(0) == 1000, "Wrong capacity");
        helper.assertTrue(handler.fill(oxygen, SIMULATE) == 1000 && second.getGasInTank(0).isEmpty(), "Simulation leaked");
        helper.assertTrue(handler.fill(oxygen, EXECUTE) == 1000 && second.getGasInTank(0).getAmount() == 1000, "Stale view");
        ItemStack copy = handler.getContainer().copy();
        helper.assertTrue(second.drain(250, SIMULATE).getAmount() == 250 && handler.getGasInTank(0).getAmount() == 1000, "Drain simulation leaked");
        second.drain(250, EXECUTE);
        GasStack air = new GasStack(gases.getHolderOrThrow(AIR), 100);
        helper.assertTrue(handler.fill(air, EXECUTE) == 0 && handler.drain(air, EXECUTE).isEmpty(), "Accepted wrong ID");
        handler.getGasInTank(0).shrink(100);
        helper.assertTrue(handler.getGasInTank(0).getAmount() == 750 && GasCanisterItem.contents(copy).getAmount() == 1000,
            "Copied canister or returned stack shared mutable storage");
        helper.assertTrue(handler.drain(oxygen, EXECUTE).getAmount() == 750 && !item.has(PneumaticsDataComponents.CANISTER_CONTENTS),
            "Drained item retained a component");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void saveAndNetwork(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var gases = access.registryOrThrow(REGISTRY);
        var air = new GasStack(gases.getHolderOrThrow(AIR), 3);
        air.set(GasStorageTests.SAMPLE, 42);
        var oxygen = new GasStack(gases.getHolderOrThrow(OXYGEN), 1);
        var gas = GasStack.mixed(gases.getHolderOrThrow(MIXED_GAS), 500, GasComposition.of(air, oxygen));
        gas.set(GasStorageTests.SAMPLE, 7);
        var item = PneumaticsItems.GAS_CANISTER.asStack();
        item.getCapability(GAS_HANDLER_ITEM).fill(gas, EXECUTE);
        var loaded = ItemStack.parse(access, item.save(access)).orElseThrow();
        helper.assertTrue(ItemStack.isSameItemSameComponents(item, loaded), "Save changed components");
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), access, ConnectionType.NEOFORGE);
        try {
            ItemStack.STREAM_CODEC.encode(buffer, loaded);
            var received = ItemStack.STREAM_CODEC.decode(buffer);
            helper.assertTrue(GasStack.matches(gas, received.getCapability(GAS_HANDLER_ITEM).getGasInTank(0)), "Lost component data");
            helper.assertTrue(!buffer.isReadable(), "Trailing item bytes");
        } finally {
            buffer.release();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void creativeInventory(GameTestHelper helper) {
        boolean combined = ModList.get().isLoaded("offworld");
        var tabs = BuiltInRegistries.CREATIVE_MODE_TAB;
        helper.assertTrue(tabs.containsKey(Pneumatics.id("main")) != combined, "Incorrect standalone tab registration");
        var tab = tabs.get(ResourceLocation.parse(combined ? "offworld:main" : "pneumatics:main"));
        var level = helper.getLevel();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess()));
        var items = tab.getDisplayItems().stream().filter(item -> item.is(PneumaticsItems.GAS_CANISTER.get())).toList();
        helper.assertTrue(items.size() == 1, "Expected just one canister");
        helper.assertTrue(GasCanisterItem.contents(items.getFirst()).isEmpty(), "Creative canister should be empty");
        var picker = new ArrayList<>(tab.getDisplayItems());
        helper.assertTrue(picker.stream().anyMatch(stack -> stack.is(PneumaticsBlocks.PRESSURIZED_TANK.asItem()))
            && picker.stream().anyMatch(stack -> stack.is(PneumaticsBlocks.CREATIVE_GAS_TANK.asItem())), "Missing tanks");
        var banners = PneumaticsCreativeTab.layout(tab, picker);
        helper.assertTrue(banners.size() == 1 && banners.get(0).namespace().equals(Pneumatics.MOD_ID), "Missing Pneumatics banner");
        helper.assertTrue(picker.subList(0, 9).stream().allMatch(ItemStack::isEmpty)
            && picker.get(9) == items.getFirst(), "Banner should occupy one empty row above the canister");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void mixedTooltip(GameTestHelper helper) {
        var gases = helper.getLevel().registryAccess().registryOrThrow(REGISTRY);
        var composition = GasComposition.of(new GasStack(gases.getHolderOrThrow(AIR), 3),
            new GasStack(gases.getHolderOrThrow(OXYGEN), 1));
        var mixed = PneumaticsItems.GAS_CANISTER.asStack();
        mixed.getCapability(GAS_HANDLER_ITEM).fill(GasStack.mixed(gases.getHolderOrThrow(MIXED_GAS), 1000, composition), EXECUTE);
        var tooltip = new ArrayList<Component>();
        mixed.getItem().appendHoverText(mixed, Item.TooltipContext.EMPTY, tooltip, TooltipFlag.NORMAL);
        helper.assertTrue(tooltip.size() == 4 && tooltip.getFirst().getString().startsWith(" ")
            && tooltip.get(1).getString().startsWith(" "), "Missing canister indent");
        helper.assertTrue(hasColor(tooltip.getFirst(), "Mixed Gas", gases.getHolderOrThrow(MIXED_GAS).value().color()),
            "Mixed gas name color");
        helper.assertTrue(hasColor(tooltip.get(1), "1", ChatFormatting.GOLD.getColor()), "Total should be gold");
        for (Component line : tooltip.subList(2, 4)) {
            boolean air = line.getString().contains("Air");
            helper.assertTrue(line.getString().startsWith("  "), "Missing ingredient indent");
            helper.assertTrue(hasColor(line, air ? "Air" : "Oxygen", gases.getHolderOrThrow(air ? AIR : OXYGEN).value().color()),
                "Ingredient name color");
            helper.assertTrue(hasColor(line, air ? "750" : "250", ChatFormatting.GRAY.getColor()), "Ingredient amount color");
        }
        String text = tooltip.stream().map(Component::getString).toList().toString();
        helper.assertTrue(text.contains("750") && text.contains("Air") && text.contains("250") && text.contains("Oxygen")
            && !text.contains("Nitrogen"), "Incorrect immediate contents: " + text);
        helper.succeed();
    }

    private static boolean hasColor(Component line, String part, int color) {
        return line.visit((style, text) -> text.contains(part)
            ? Optional.of(style.getColor() != null && style.getColor().getValue() == color)
            : Optional.<Boolean>empty(), Style.EMPTY).orElse(false);
    }
}
