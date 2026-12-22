package com.blorbee.pneumatics;

import com.blorbee.pneumatics.api.gas.GasComposition;
import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.content.canister.GasCanisterItem;
import com.blorbee.pneumatics.content.tank.PressurizedTankBlockEntity;
import com.blorbee.pneumatics.data.GasTooltip;
import com.blorbee.pneumatics.registry.PneumaticsBlocks;
import com.blorbee.pneumatics.registry.PneumaticsItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;

import static com.blorbee.pneumatics.api.PneumaticsCapabilities.GAS_HANDLER_BLOCK;
import static com.blorbee.pneumatics.api.PneumaticsCapabilities.GAS_HANDLER_ITEM;
import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.EXECUTE;
import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.SIMULATE;
import static com.blorbee.pneumatics.registry.PneumaticsGases.*;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public final class PressurizedTankTests {
    private static final String TEMPLATE = "village/plains/plains_lamp_1";
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static PressurizedTankBlockEntity place(GameTestHelper helper, Block block) {
        helper.setBlock(POS, block);
        return (PressurizedTankBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(POS));
    }

    @GameTest(template = TEMPLATE)
    public static void pressureAndCapacity(GameTestHelper helper) {
        var tank = place(helper, PneumaticsBlocks.PRESSURIZED_TANK.get());
        var level = helper.getLevel();
        var gases = level.registryAccess().registryOrThrow(REGISTRY);
        GasStack air = new GasStack(gases.getHolderOrThrow(AIR), 1000);
        var handler = level.getCapability(GAS_HANDLER_BLOCK, tank.getBlockPos(), null);
        int capacity = FluidTankBlockEntity.getCapacityMultiplier();
        helper.assertTrue(handler.getTankCapacity(0) == capacity, "Capacity differs from Create");
        var lines = new ArrayList<Component>();
        GasTooltip.goggles(handler.getGasInTank(0), capacity, (line, indent) -> lines.add(line.component()));
        helper.assertTrue(lines.size() == 2, "Empty goggle layout");
        for (Direction side : Direction.values())
            helper.assertTrue(level.getCapability(GAS_HANDLER_BLOCK, tank.getBlockPos(), side) == handler, "Missing side " + side);
        helper.assertTrue(handler.fill(air, SIMULATE) == 1000 && tank.getPressure() == 0, "Simulation mutated storage");
        helper.assertTrue(handler.fill(air, EXECUTE) == 1000 && tank.getPressure() == 256 * (1000.0 / capacity), "Wrong partial pressure");
        lines.clear();
        GasTooltip.goggles(handler.getGasInTank(0), capacity, (line, indent) -> lines.add(line.component()));
        helper.assertTrue(lines.size() == 3, "Filled goggle layout");
        helper.assertTrue(handler.fill(new GasStack(gases.getHolderOrThrow(OXYGEN), 1), EXECUTE) == 0, "Accepted Oxygen into Air");
        helper.assertTrue(handler.fill(air.copyWithAmount(capacity), EXECUTE) == capacity - 1000 && tank.getPressure() == 256, "Overfilled");
        helper.assertTrue(handler.drain(Integer.MAX_VALUE, EXECUTE).getAmount() == capacity && tank.getPressure() == 0, "Wrong drain");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void canisterAndSupply(GameTestHelper helper) {
        var source = place(helper, PneumaticsBlocks.CREATIVE_GAS_TANK.get());
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        var gases = helper.getLevel().registryAccess().registryOrThrow(REGISTRY);
        helper.assertTrue(PneumaticsBlocks.CREATIVE_GAS_TANK.asStack().getRarity() == Rarity.EPIC, "Creative tank rarity");
        helper.assertTrue(PneumaticsBlocks.PRESSURIZED_TANK.asStack().getRarity() == Rarity.COMMON, "Normal tank rarity");
        var supply = source.getGasHandler();
        int capacity = FluidTankBlockEntity.getCapacityMultiplier();
        helper.useBlock(POS, player);
        helper.assertTrue(supply.drain(1000, EXECUTE).isEmpty() && source.getGasColor() == 0, "Source must start empty");
        ItemStack item = PneumaticsItems.GAS_CANISTER.asStack();
        var canister = item.getCapability(GAS_HANDLER_ITEM);
        GasStack air = new GasStack(gases.getHolderOrThrow(AIR), 1000);
        canister.fill(air, EXECUTE);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        helper.useBlock(POS, player);
        helper.assertTrue(supply.getGasInTank(0).is(AIR) && supply.fill(air, EXECUTE) == 0, "Source selection failed");
        helper.assertTrue(GasStack.matches(air, canister.getGasInTank(0)), "Source consumed sample");
        helper.assertTrue(!source.addToGoggleTooltip(new ArrayList<>(), false), "Creative goggles should be hidden");
        canister.drain(1000, EXECUTE);
        GasStack oxygen = new GasStack(gases.getHolderOrThrow(OXYGEN), 1000);
        canister.fill(oxygen, EXECUTE);
        helper.useBlock(POS, player);
        helper.assertTrue(source.getGasColor() == (0xFF000000 | oxygen.getGasHolder().value().color()), "Wrong window color");
        for (int i = 0; i < 10; i++)
            helper.assertTrue(GasStack.matches(oxygen, supply.drain(1000, EXECUTE)), "Creative supply depleted");
        helper.assertTrue(supply.getGasInTank(0).getAmount() == capacity, "Source is not full");

        assertNoExtraction(helper, source);
        var tank = place(helper, PneumaticsBlocks.PRESSURIZED_TANK.get());
        helper.useBlock(POS, player);
        helper.assertTrue(GasStack.matches(oxygen, GasCanisterItem.contents(item)), "Creative insertion consumed gas");
        helper.assertTrue(GasStack.matches(oxygen, tank.getGasHandler().getGasInTank(0)), "Wrong inserted sample");
        tank.getGasHandler().drain(capacity, EXECUTE);
        tank.getGasHandler().fill(oxygen.copyWithAmount(capacity - 250), EXECUTE);
        helper.useBlock(POS, player);
        helper.assertTrue(tank.getPressure() == 256 && GasStack.matches(oxygen, GasCanisterItem.contents(item)),
            "Partial fill consumed creative sample");
        assertNoExtraction(helper, tank);
        helper.succeed();
    }

    private static void assertNoExtraction(GameTestHelper helper, PressurizedTankBlockEntity tank) {
        GasStack before = tank.getGasHandler().getGasInTank(0);
        for (GameType mode : new GameType[]{GameType.SURVIVAL, GameType.CREATIVE}) {
            var player = helper.makeMockPlayer(mode);
            var empty = PneumaticsItems.GAS_CANISTER.asStack();
            player.setItemInHand(InteractionHand.MAIN_HAND, empty);
            helper.useBlock(POS, player);
            helper.assertTrue(GasCanisterItem.contents(player.getMainHandItem()).isEmpty(), "Extracted gas in " + mode);
            helper.assertTrue(GasStack.matches(before, tank.getGasHandler().getGasInTank(0)), "Tank changed in " + mode);
        }
    }

    @GameTest(template = TEMPLATE)
    public static void rejectWithoutLoss(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var gases = helper.getLevel().registryAccess().registryOrThrow(REGISTRY);
        ItemStack item = PneumaticsItems.GAS_CANISTER.asStack();
        GasStack air = new GasStack(gases.getHolderOrThrow(AIR), 1000);
        item.getCapability(GAS_HANDLER_ITEM).fill(air, EXECUTE);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var source = place(helper, PneumaticsBlocks.CREATIVE_GAS_TANK.get());
        helper.useBlock(POS, player);
        helper.assertTrue(source.getGasHandler().getGasInTank(0).isEmpty(), "Survival changed creative selection");
        var tank = place(helper, PneumaticsBlocks.PRESSURIZED_TANK.get());
        helper.useBlock(POS, player);
        helper.assertTrue(tank.getPressure() == 0, "Survival inserted gas");
        helper.assertTrue(GasStack.matches(air, GasCanisterItem.contents(item)), "Survival lost gas");
        GasStack oxygen = new GasStack(gases.getHolderOrThrow(OXYGEN), 250);
        tank.getGasHandler().fill(oxygen, EXECUTE);
        var creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.setItemInHand(InteractionHand.MAIN_HAND, item);
        helper.useBlock(POS, creative);
        helper.assertTrue(GasStack.matches(oxygen, tank.getGasHandler().getGasInTank(0)), "Rejected transfer changed tank");
        helper.assertTrue(GasStack.matches(air, GasCanisterItem.contents(item)), "Rejected transfer changed canister");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void persistSyncAndMine(GameTestHelper helper) {
        var block = PneumaticsBlocks.PRESSURIZED_TANK.get();
        var tank = place(helper, block);
        var level = helper.getLevel();
        var access = level.registryAccess();
        var gases = access.registryOrThrow(REGISTRY);
        var composition = GasComposition.of(new GasStack(gases.getHolderOrThrow(AIR), 3),
            new GasStack(gases.getHolderOrThrow(OXYGEN), 1));
        GasStack gas = GasStack.mixed(gases.getHolderOrThrow(MIXED_GAS), 2375, composition);
        gas.set(GasStorageTests.SAMPLE, 42);
        tank.getGasHandler().fill(gas, EXECUTE);
        var copy = (PressurizedTankBlockEntity) block.newBlockEntity(tank.getBlockPos(), tank.getBlockState());
        copy.loadWithComponents(tank.saveWithoutMetadata(access), access);
        helper.assertTrue(GasStack.matches(gas, copy.getGasHandler().getGasInTank(0)), "Save lost components");
        var drops = Block.getDrops(tank.getBlockState(), level, tank.getBlockPos(), tank);
        helper.assertTrue(drops.size() == 1, "Expected one tank drop");
        copy.getGasHandler().drain(Integer.MAX_VALUE, EXECUTE);
        copy.applyComponentsFromItemStack(drops.getFirst());
        helper.assertTrue(copy.getPressure() == 0 && ItemStack.isSameItemSameComponents(drops.getFirst(), new ItemStack(block)),
            "Tank drop retained gas");
        copy.getGasHandler().fill(gas, EXECUTE);
        tank.getGasHandler().drain(Integer.MAX_VALUE, EXECUTE);
        copy.handleUpdateTag(tank.getUpdateTag(access), access);
        helper.assertTrue(copy.getPressure() == 0 && copy.getGasColor() == 0, "Stale client contents");
        tank.getGasHandler().fill(gas, EXECUTE);
        copy.handleUpdateTag(tank.getUpdateTag(access), access);
        helper.assertTrue(GasStack.matches(gas, copy.getGasHandler().getGasInTank(0)) && copy.getGasColor() != 0, "Sync lost gas or color");
        helper.succeed();
    }
}
