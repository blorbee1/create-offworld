package com.blorbee.atmos;

import com.blorbee.atmos.api.gas.GasComposition;
import com.blorbee.atmos.api.gas.GasStack;
import com.blorbee.atmos.api.storage.IGasHandler;
import com.blorbee.atmos.api.storage.IGasHandlerItem;
import com.blorbee.atmos.content.canister.GasCanisterItem;
import com.blorbee.atmos.content.tank.PressurizedTankBlock;
import com.blorbee.atmos.content.tank.PressurizedTankBlockEntity;
import com.blorbee.atmos.content.tank.PressurizedVesselBlock;
import com.blorbee.atmos.data.GasTooltip;
import com.blorbee.atmos.registry.AtmosBlocks;
import com.blorbee.atmos.registry.AtmosItems;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.blorbee.atmos.api.AtmosCapabilities.GAS_HANDLER_BLOCK;
import static com.blorbee.atmos.api.AtmosCapabilities.GAS_HANDLER_ITEM;
import static com.blorbee.atmos.api.storage.IGasHandler.Action.EXECUTE;
import static com.blorbee.atmos.api.storage.IGasHandler.Action.SIMULATE;
import static com.blorbee.atmos.registry.AtmosGases.*;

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
        PressurizedTankBlockEntity tank = place(helper, AtmosBlocks.PRESSURIZED_TANK.get());
        ServerLevel level = helper.getLevel();
        var gases = level.registryAccess().registryOrThrow(REGISTRY);
        GasStack air = new GasStack(gases.getHolderOrThrow(AIR), 1000);
        IGasHandler handler = level.getCapability(GAS_HANDLER_BLOCK, tank.getBlockPos(), null);
        int capacity = FluidTankBlockEntity.getCapacityMultiplier();
        helper.assertTrue(handler.getTankCapacity(0) == capacity, "Capacity differs from Create");
        List<Component> lines = new ArrayList<Component>();
        GasTooltip.goggles(handler.getGasInTank(0), capacity, tank.getPressure(), (line, indent) -> lines.add(line.component()));
        helper.assertTrue(lines.size() == 3 && lines.getLast().getString().contains("0 PU"), "Empty goggle layout");
        for (Direction side : Direction.values()) {
            helper.assertTrue(level.getCapability(GAS_HANDLER_BLOCK, tank.getBlockPos(), side) == handler, "Missing side " + side);
        }
        helper.assertTrue(handler.fill(air, SIMULATE) == 1000 && tank.getPressure() == 0, "Simulation mutated storage");
        helper.assertTrue(handler.fill(air, EXECUTE) == 1000 && tank.getPressure() == 256 * (1000.0 / capacity), "Wrong partial pressure");
        lines.clear();
        GasTooltip.goggles(handler.getGasInTank(0), capacity, tank.getPressure(), (line, indent) -> lines.add(line.component()));
        helper.assertTrue(lines.size() == 4 && lines.getLast().getString().contains("32 PU"), "Filled goggle layout");
        helper.assertTrue(handler.fill(new GasStack(gases.getHolderOrThrow(OXYGEN), 1), EXECUTE) == 0, "Accepted Oxygen into Air");
        helper.assertTrue(handler.fill(air.copyWithAmount(capacity), EXECUTE) == capacity - 1000 && tank.getPressure() == 256, "Overfilled");
        helper.assertTrue(handler.drain(Integer.MAX_VALUE, EXECUTE).getAmount() == capacity && tank.getPressure() == 0, "Wrong drain");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void canisterAndSupply(GameTestHelper helper) {
        PressurizedTankBlockEntity source = place(helper, AtmosBlocks.CREATIVE_GAS_TANK.get());
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        var gases = helper.getLevel().registryAccess().registryOrThrow(REGISTRY);
        helper.assertTrue(AtmosBlocks.CREATIVE_GAS_TANK.asStack().getRarity() == Rarity.EPIC, "Creative tank rarity");
        helper.assertTrue(AtmosBlocks.PRESSURIZED_TANK.asStack().getRarity() == Rarity.COMMON, "Normal tank rarity");
        IGasHandler supply = source.getGasHandler();
        int capacity = FluidTankBlockEntity.getCapacityMultiplier();
        helper.useBlock(POS, player);
        helper.assertTrue(supply.drain(1000, EXECUTE).isEmpty() && source.getGasColor() == 0, "Source must start empty");
        ItemStack item = AtmosItems.GAS_CANISTER.asStack();
        IGasHandlerItem canister = item.getCapability(GAS_HANDLER_ITEM);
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
        for (int i = 0; i < 10; i++) {
            helper.assertTrue(GasStack.matches(oxygen, supply.drain(1000, EXECUTE)), "Creative supply depleted");
        }
        helper.assertTrue(supply.getGasInTank(0).getAmount() == capacity, "Source is not full");

        assertNoExtraction(helper, source);
        PressurizedTankBlockEntity tank = place(helper, AtmosBlocks.PRESSURIZED_TANK.get());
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
            Player player = helper.makeMockPlayer(mode);
            ItemStack empty = AtmosItems.GAS_CANISTER.asStack();
            player.setItemInHand(InteractionHand.MAIN_HAND, empty);
            helper.useBlock(POS, player);
            helper.assertTrue(GasCanisterItem.contents(player.getMainHandItem()).isEmpty(), "Extracted gas in " + mode);
            helper.assertTrue(GasStack.matches(before, tank.getGasHandler().getGasInTank(0)), "Tank changed in " + mode);
        }
    }

    @GameTest(template = TEMPLATE)
    public static void rejectWithoutLoss(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var gases = helper.getLevel().registryAccess().registryOrThrow(REGISTRY);
        ItemStack item = AtmosItems.GAS_CANISTER.asStack();
        GasStack air = new GasStack(gases.getHolderOrThrow(AIR), 1000);
        item.getCapability(GAS_HANDLER_ITEM).fill(air, EXECUTE);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        PressurizedTankBlockEntity source = place(helper, AtmosBlocks.CREATIVE_GAS_TANK.get());
        helper.useBlock(POS, player);
        helper.assertTrue(source.getGasHandler().getGasInTank(0).isEmpty(), "Survival changed creative selection");
        PressurizedTankBlockEntity tank = place(helper, AtmosBlocks.PRESSURIZED_TANK.get());
        helper.useBlock(POS, player);
        helper.assertTrue(tank.getPressure() == 0, "Survival inserted gas");
        helper.assertTrue(GasStack.matches(air, GasCanisterItem.contents(item)), "Survival lost gas");
        GasStack oxygen = new GasStack(gases.getHolderOrThrow(OXYGEN), 250);
        tank.getGasHandler().fill(oxygen, EXECUTE);
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.setItemInHand(InteractionHand.MAIN_HAND, item);
        helper.useBlock(POS, creative);
        helper.assertTrue(GasStack.matches(oxygen, tank.getGasHandler().getGasInTank(0)), "Rejected transfer changed tank");
        helper.assertTrue(GasStack.matches(air, GasCanisterItem.contents(item)), "Rejected transfer changed canister");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void persistSyncAndMine(GameTestHelper helper) {
        PressurizedTankBlock block = AtmosBlocks.PRESSURIZED_TANK.get();
        PressurizedTankBlockEntity tank = place(helper, block);
        ServerLevel level = helper.getLevel();
        var access = level.registryAccess();
        var gases = access.registryOrThrow(REGISTRY);
        GasComposition composition = GasComposition.of(new GasStack(gases.getHolderOrThrow(AIR), 3),
            new GasStack(gases.getHolderOrThrow(OXYGEN), 1));
        GasStack gas = GasStack.mixed(gases.getHolderOrThrow(MIXED_GAS), 2375, composition);
        gas.set(GasStorageTests.SAMPLE, 42);
        tank.getGasHandler().fill(gas, EXECUTE);
        var copy = (PressurizedTankBlockEntity) block.newBlockEntity(tank.getBlockPos(), tank.getBlockState());
        copy.loadWithComponents(tank.saveWithoutMetadata(access), access);
        helper.assertTrue(GasStack.matches(gas, copy.getGasHandler().getGasInTank(0)), "Save lost components");
        List<ItemStack> drops = Block.getDrops(tank.getBlockState(), level, tank.getBlockPos(), tank);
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

    @GameTest(template = TEMPLATE)
    public static void splitAndRejoin(GameTestHelper helper) {
        PressurizedTankBlock block = AtmosBlocks.PRESSURIZED_TANK.get();
        PressurizedTankBlockEntity base = place(helper, block);
        helper.setBlock(POS.above(), block);
        helper.setBlock(POS.above(2), block);
        ServerLevel level = helper.getLevel();
        int unit = FluidTankBlockEntity.getCapacityMultiplier();
        var top = (PressurizedTankBlockEntity) level.getBlockEntity(base.getBlockPos().above(2));
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(top.getController().equals(base.getBlockPos()), "Column did not form");
            GasStack air = new GasStack(level.registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(AIR), unit + 17);
            helper.assertTrue(top.getGasHandler().fill(air, EXECUTE) == unit + 17, "Member insert failed");
            helper.assertTrue(base.getGasHandler().getTankCapacity(0) == unit * 3, "Wrong capacity");
            var copy = (PressurizedTankBlockEntity) block.newBlockEntity(top.getBlockPos(), top.getBlockState());
            copy.handleUpdateTag(top.getUpdateTag(level.registryAccess()), level.registryAccess());
            helper.assertTrue(copy.getGasHandler().getGasInTank(0).getAmount() == unit + 17
                && copy.getController().equals(base.getBlockPos()) && copy.getPressure() == base.getPressure(), "Member sync failed");
            helper.setBlock(POS.above(), Blocks.AIR);
            helper.assertTrue(base.getGasHandler().getGasInTank(0).getAmount() == unit
                && top.getGasHandler().getGasInTank(0).getAmount() == 17, "Split changed gas");
            helper.setBlock(POS.above(), block);
            helper.runAfterDelay(4, () -> {
                helper.assertTrue(GasStack.matches(air, top.getGasHandler().getGasInTank(0)), "Rejoin changed gas");
                helper.setBlock(POS, Blocks.AIR);
                helper.runAfterDelay(4, () -> {
                    helper.assertTrue(GasStack.matches(air, top.getGasHandler().getGasInTank(0)), "Lost controller gas");
                    helper.setBlock(POS.above(), Blocks.AIR);
                    helper.assertTrue(top.getGasHandler().getGasInTank(0).getAmount() == unit, "Wrong overflow");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = TEMPLATE)
    public static void wideTank(GameTestHelper helper) {
        PressurizedTankBlock block = AtmosBlocks.PRESSURIZED_TANK.get();
        PressurizedTankBlockEntity base = place(helper, block);
        for (BlockPos pos : BlockPos.betweenClosed(POS, POS.offset(1, 1, 1))) {
            helper.setBlock(pos.immutable(), block);
        }
        helper.runAfterDelay(4, () -> {
            int unit = FluidTankBlockEntity.getCapacityMultiplier();
            helper.assertTrue(base.getGasHandler().getTankCapacity(0) == unit * 8, "Incomplete square tank");
            for (BlockPos pos : BlockPos.betweenClosed(POS, POS.offset(1, 1, 1))) {
                var part = (PressurizedTankBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
                helper.assertTrue(part.getGasHandler() == base.getGasHandler(), "Multiple storage handlers");
            }
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void tankWindows(GameTestHelper helper) {
        PressurizedTankBlock block = AtmosBlocks.PRESSURIZED_TANK.get();
        PressurizedTankBlockEntity base = place(helper, block);
        helper.setBlock(POS.above(), block);
        helper.runAfterDelay(4, () -> {
            Player player = helper.makeMockPlayer(GameType.CREATIVE);
            player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
            BlockPos pos = base.getBlockPos().above();
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
            UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
            player.getMainHandItem().useOn(context);
            helper.assertTrue(!base.getBlockState().getValue(PressurizedTankBlock.WINDOW), "Controller window stayed open");
            helper.assertTrue(!helper.getBlockState(POS.above()).getValue(PressurizedTankBlock.WINDOW), "Upper window stayed open");
            player.getMainHandItem().useOn(context);
            helper.assertTrue(base.getBlockState().getValue(PressurizedTankBlock.WINDOW), "Controller window did not reopen");
            helper.assertTrue(helper.getBlockState(POS.above()).getValue(PressurizedTankBlock.WINDOW), "Upper window did not reopen");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void horizontalVessel(GameTestHelper helper) {
        BlockState state = AtmosBlocks.PRESSURIZED_VESSEL.getDefaultState().setValue(PressurizedVesselBlock.AXIS, Direction.Axis.X);
        helper.setBlock(POS, state);
        helper.setBlock(POS.east(), state);
        PressurizedTankBlockEntity tank = (PressurizedTankBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(POS));
        int unit = FluidTankBlockEntity.getCapacityMultiplier();
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(tank.getGasHandler().getTankCapacity(0) == unit * 2, "Horizontal vessel failed");
            helper.setBlock(POS, state.rotate(Rotation.CLOCKWISE_90));
            helper.runAfterDelay(4, () -> {
                helper.assertTrue(tank.getGasHandler().getTankCapacity(0) == unit, "Perpendicular vessels joined");
                helper.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE)
    public static void incompatibleColumn(GameTestHelper helper) {
        PressurizedTankBlock block = AtmosBlocks.PRESSURIZED_TANK.get();
        PressurizedTankBlockEntity base = place(helper, block);
        helper.setBlock(POS.above(), block);
        var top = (PressurizedTankBlockEntity) helper.getLevel().getBlockEntity(base.getBlockPos().above());
        var gases = helper.getLevel().registryAccess().registryOrThrow(REGISTRY);
        base.getGasHandler().fill(new GasStack(gases.getHolderOrThrow(AIR), 1), EXECUTE);
        top.getGasHandler().fill(new GasStack(gases.getHolderOrThrow(OXYGEN), 1), EXECUTE);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(!base.getController().equals(top.getController()), "Different gases joined");
            top.getGasHandler().drain(1, EXECUTE);
            helper.runAfterDelay(4, () -> {
                helper.assertTrue(base.getController().equals(top.getController()), "Empty part did not rejoin");
                helper.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE)
    public static void tankLimits(GameTestHelper helper) {
        PressurizedTankBlock block = AtmosBlocks.PRESSURIZED_TANK.get();
        PressurizedTankBlockEntity base = place(helper, block);
        for (int i = 1; i < 10; i++) {
            helper.setBlock(POS.above(i), block);
        }
        Block creative = AtmosBlocks.CREATIVE_GAS_TANK.get();
        helper.setBlock(POS.east(), creative);
        helper.setBlock(POS.east().above(), creative);
        helper.runAfterDelay(5, () -> {
            int unit = FluidTankBlockEntity.getCapacityMultiplier();
            PressurizedTankBlockEntity source = (PressurizedTankBlockEntity) helper.getLevel().getBlockEntity(base.getBlockPos().east());
            helper.assertTrue(source.getGasHandler().getTankCapacity(0) == unit, "Creative tanks merged");
            helper.assertTrue(base.getGasHandler().getTankCapacity(0) == 9 * unit, "Height limit failed");
            helper.assertTrue(base.getBlockState().getValue(BlockStateProperties.UP), "Missing connected frame");
            helper.assertTrue(!helper.getBlockState(POS.above(8)).getValue(BlockStateProperties.UP), "Joined across cap");
            helper.succeed();
        });
    }

    private static void expand(GameTestHelper helper, Block block, BlockPos pos, Direction face, int count, int left) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(block, count);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(stack.getCount() == left, "Wrong survival cost, remaining " + stack.getCount());
    }

    @GameTest(template = TEMPLATE)
    public static void tankLayerCost(GameTestHelper helper) {
        PressurizedTankBlock block = AtmosBlocks.PRESSURIZED_TANK.get();
        PressurizedTankBlockEntity base = place(helper, block);
        // Clear the lamp post above the test pad.
        for (BlockPos pos : BlockPos.betweenClosed(POS.above(), POS.offset(2, 2, 2))) {
            helper.setBlock(pos.immutable(), Blocks.AIR);
        }
        for (BlockPos pos : BlockPos.betweenClosed(POS, POS.offset(2, 0, 2))) {
            helper.setBlock(pos.immutable(), block);
        }
        helper.runAfterDelay(4, () -> {
            expand(helper, block, base.getBlockPos(), Direction.UP, 11, 2);
            helper.runAfterDelay(4, () -> {
                helper.assertTrue(base.getGasHandler().getTankCapacity(0) == 18 * FluidTankBlockEntity.getCapacityMultiplier(),
                    "3x3 layer did not form");
                helper.assertTrue(base.getBlockState().getValue(PressurizedTankBlock.WIDE), "Missing three-wide frame");
                expand(helper, block, base.getBlockPos().above(), Direction.UP, 2, 0);
                int placed = 0;
                for (BlockPos pos : BlockPos.betweenClosed(POS.above(2), POS.offset(2, 2, 2))) {
                    if (helper.getBlockState(pos).is(block))
                        placed++;
                }
                helper.assertTrue(placed == 2, "Short stack placed " + placed);
                BlockPos blocked = POS.offset(2, 2, 2);
                helper.setBlock(blocked, Blocks.STONE);
                expand(helper, block, base.getBlockPos().offset(1, 1, 1), Direction.UP, 9, 3);
                helper.assertTrue(helper.getBlockState(blocked).is(Blocks.STONE), "Replaced obstruction");
                helper.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE)
    public static void vesselLayerCost(GameTestHelper helper) {
        Block block = AtmosBlocks.PRESSURIZED_VESSEL.get();
        BlockState state = block.defaultBlockState().setValue(PressurizedVesselBlock.AXIS, Direction.Axis.X);
        for (BlockPos pos : BlockPos.betweenClosed(POS, POS.offset(0, 1, 1))) {
            helper.setBlock(pos.immutable(), state);
        }
        helper.runAfterDelay(4, () -> {
            PressurizedTankBlockEntity base = (PressurizedTankBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(POS));
            expand(helper, block, base.getBlockPos(), Direction.EAST, 4, 0);
            helper.runAfterDelay(4, () -> {
                helper.assertTrue(base.getGasHandler().getTankCapacity(0) == 8 * FluidTankBlockEntity.getCapacityMultiplier(),
                    "Horizontal layer did not form");
                helper.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE)
    public static void wrenchTanks(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        for (var entry : List.of(AtmosBlocks.PRESSURIZED_TANK, AtmosBlocks.CREATIVE_GAS_TANK)) {
            PressurizedTankBlockEntity tank = place(helper, entry.get());
            BlockPos pos = tank.getBlockPos();
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(helper.getBlockState(POS).isAir(), "Wrench did not remove " + entry.getId());
        }
        helper.succeed();
    }
}
