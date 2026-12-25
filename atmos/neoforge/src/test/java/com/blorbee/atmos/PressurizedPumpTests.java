package com.blorbee.atmos;

import com.blorbee.atmos.api.gas.GasStack;
import com.blorbee.atmos.api.storage.IGasHandler;
import com.blorbee.atmos.content.pipe.EncasedPressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.GasPipeFlows;
import com.blorbee.atmos.content.pipe.GlassPressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.GlassPressurizedPipeBlockEntity;
import com.blorbee.atmos.content.pipe.PressurizedPipeBlock;
import com.blorbee.atmos.content.pipe.PressurizedPumpBlock;
import com.blorbee.atmos.content.pipe.PressurizedPumpBlockEntity;
import com.blorbee.atmos.content.pipe.PressurizedValveBlock;
import com.blorbee.atmos.content.pipe.PressurizedValveBlockEntity;
import com.blorbee.atmos.registry.AtmosBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.FluidPropagator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.blorbee.atmos.api.AtmosCapabilities.GAS_HANDLER_BLOCK;
import static com.blorbee.atmos.api.storage.IGasHandler.Action.EXECUTE;
import static com.blorbee.atmos.registry.AtmosGases.*;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class PressurizedPumpTests {
    private static final String TEMPLATE = "village/plains/plains_lamp_1";
    private static final BlockPos BASE = new BlockPos(1, 1, 1);

    private record Line(IGasHandler source, IGasHandler target, PressurizedPumpBlockEntity pump, GasStack air) {}

    private static Line line(GameTestHelper helper) {
        helper.setBlock(BASE, AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(BASE.above(4), AtmosBlocks.PRESSURIZED_TANK.get());
        BlockState pipe = AtmosBlocks.PRESSURIZED_PIPE.getDefaultState().setValue(PipeBlock.DOWN, true).setValue(PipeBlock.UP, true);
        helper.setBlock(BASE.above(), pipe);
        helper.setBlock(BASE.above(3), pipe);
        helper.setBlock(BASE.above(2), AtmosBlocks.PRESSURIZED_PUMP.getDefaultState().setValue(PressurizedPumpBlock.FACING, Direction.UP));
        IGasHandler source = helper.getLevel().getCapability(GAS_HANDLER_BLOCK, helper.absolutePos(BASE), Direction.UP);
        IGasHandler target = helper.getLevel().getCapability(GAS_HANDLER_BLOCK, helper.absolutePos(BASE.above(4)), Direction.DOWN);
        PressurizedPumpBlockEntity pump = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE.above(2)));
        GasStack air = new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(AIR), 1000);
        source.fill(air, EXECUTE);
        tick(pump, 1);
        helper.assertTrue(target.getGasInTank(0).isEmpty(), "Passive transfer");
        return new Line(source, target, pump, air);
    }

    private static void tick(PressurizedPumpBlockEntity pump, int count) {
        for (int i = 0; i < count; i++) {
            pump.tick();
            GasPipeFlows.finishTick((ServerLevel) pump.getLevel());
        }
    }

    @GameTest(template = TEMPLATE)
    public static void pumpAndReverse(GameTestHelper helper) {
        Line line = line(helper);
        line.pump.setSpeed(1);
        tick(line.pump, 42);
        helper.assertTrue(line.target.getGasInTank(0).isEmpty(), "Transferred before the gas reached the outlet");
        tick(line.pump, 3);
        helper.assertTrue(line.target.getGasInTank(0).isEmpty(), "Rounded fractional rate up");
        tick(line.pump, 1);
        helper.assertTrue(line.target.getGasInTank(0).getAmount() == 1, "Lost fractional credit");
        line.pump.setSpeed(-64);
        tick(line.pump, 1);
        helper.assertTrue(line.target.getGasInTank(0).getAmount() == 17, "Rotation sign changed flow");
        BlockPos pos = line.pump.getBlockPos();
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(line.pump.getBlockState().getValue(PressurizedPumpBlock.FACING) == Direction.DOWN, "Wrench reversal failed");
        line.pump.setSpeed(128);
        tick(line.pump, 3);
        helper.assertTrue(GasStack.matches(line.source.getGasInTank(0), line.air) && line.target.getGasInTank(0).isEmpty(), "Reversal lost gas");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void backpressure(GameTestHelper helper) {
        Line line = line(helper);
        line.pump.setSpeed(64);
        int capacity = line.target.getTankCapacity(0);
        line.target.fill(line.air.copyWithAmount(capacity - 7), EXECUTE);
        tick(line.pump, 7);
        helper.assertTrue(line.source.getGasInTank(0).getAmount() == 993 && line.target.getGasInTank(0).getAmount() == capacity,
            "Full target lost gas");
        line.target.drain(100, EXECUTE);
        tick(line.pump, 1);
        helper.assertTrue(line.source.getGasInTank(0).getAmount() == 977, "Did not resume at normal speed");
        helper.setBlock(BASE.above(), Blocks.AIR);
        tick(line.pump, 1);
        helper.assertTrue(line.source.getGasInTank(0).getAmount() == 977, "Used stale source");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void incompatiblePumpOutput(GameTestHelper helper) {
        Line line = line(helper);
        line.pump.setSpeed(128);
        GasStack oxygen = new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(OXYGEN), 100);
        line.target.fill(oxygen, EXECUTE);
        tick(line.pump, 3);
        helper.assertTrue(GasStack.matches(line.air, line.source.getGasInTank(0)) && GasStack.matches(oxygen, line.target.getGasInTank(0)),
            "Incompatible gas changed");
        line.target.drain(100, EXECUTE);
        tick(line.pump, 1);
        helper.assertTrue(line.target.getGasInTank(0).getAmount() == 32, "Compatible output did not reopen");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pipeBend(GameTestHelper helper) {
        Line line = line(helper);
        line.pump.setSpeed(32);
        helper.setBlock(BASE.above(4), Blocks.AIR);
        BlockPos end = BASE.above(3).east();
        helper.setBlock(end, AtmosBlocks.PRESSURIZED_VESSEL.get());
        tick(line.pump, 10);
        IGasHandler vessel = helper.getLevel().getCapability(GAS_HANDLER_BLOCK, helper.absolutePos(end), Direction.WEST);
        helper.assertTrue(vessel.getGasInTank(0).getAmount() == 8, "Pipe did not turn into vessel");
        helper.setBlock(end, Blocks.AIR);
        tick(line.pump, 1);
        helper.assertTrue(line.source.getGasInTank(0).getAmount() == 992, "Open pipe consumed gas");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pumpRange(GameTestHelper helper) {
        Line line = line(helper);
        int range = FluidPropagator.getPumpRange();
        BlockState pipe = AtmosBlocks.PRESSURIZED_PIPE.getDefaultState().setValue(PipeBlock.DOWN, true).setValue(PipeBlock.UP, true);
        BlockPos pump = BASE.above(2);
        for (int i = 2; i <= range + 1; i++) {
            helper.setBlock(pump.above(i), pipe);
        }
        helper.setBlock(pump.above(range + 2), AtmosBlocks.PRESSURIZED_TANK.get());
        line.pump.setSpeed(64);
        tick(line.pump, 2 * (range + 4));
        helper.assertTrue(GasStack.matches(line.source.getGasInTank(0), line.air), "Exceeded pump range");

        BlockPos relayPos = pump.above(range + 1);
        helper.setBlock(relayPos, AtmosBlocks.PRESSURIZED_PUMP.getDefaultState()
            .setValue(PressurizedPumpBlock.FACING, Direction.UP));
        PressurizedPumpBlockEntity relay = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relayPos));
        tick(line.pump, 4);
        helper.assertTrue(GasStack.matches(line.source.getGasInTank(0), line.air), "Used unpowered relay");
        relay.setSpeed(16);
        tick(line.pump, 5);
        IGasHandler target = helper.getLevel().getCapability(GAS_HANDLER_BLOCK, helper.absolutePos(relayPos.above()), Direction.DOWN);
        helper.assertTrue(target.getGasInTank(0).getAmount() == 0, "Skipped relay travel time");
        tick(line.pump, 1);
        helper.assertTrue(target.getGasInTank(0).getAmount() == 4 && line.source.getGasInTank(0).getAmount() == 996,
            "Powered relay did not extend the route at its own rate");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void branchRedistribution(GameTestHelper helper) {
        Line line = line(helper);
        BlockPos branch = BASE.above(3).east();
        helper.setBlock(branch, AtmosBlocks.PRESSURIZED_VESSEL.get());
        IGasHandler other = handler(helper, branch);
        int capacity = other.getTankCapacity(0);
        other.fill(line.air.copyWithAmount(capacity - 3), EXECUTE);
        line.pump.setSpeed(64);
        tick(line.pump, 6);
        helper.assertTrue(other.getGasInTank(0).getAmount() == capacity, "Small branch did not fill");
        helper.assertTrue(line.target.getGasInTank(0).getAmount() == 13, "Unused share was not redistributed");
        tick(line.pump, 1);
        helper.assertTrue(line.target.getGasInTank(0).getAmount() == 29 && line.source.getGasInTank(0).getAmount() == 968,
            "Full branch slowed the remaining destination");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void valveAndPipeVariants(GameTestHelper helper) {
        Line line = line(helper);
        helper.setBlock(BASE.above(), AtmosBlocks.GLASS_PRESSURIZED_PIPE.getDefaultState()
            .setValue(PipeBlock.UP, true).setValue(PipeBlock.DOWN, true));
        helper.setBlock(BASE.above(3), AtmosBlocks.PRESSURIZED_VALVE.getDefaultState()
            .setValue(PressurizedValveBlock.FACING, Direction.NORTH)
            .setValue(PressurizedValveBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        PressurizedValveBlockEntity valve = (PressurizedValveBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE.above(3)));
        line.pump.setSpeed(128);
        tick(line.pump, 4);
        helper.assertTrue(line.target.getGasInTank(0).isEmpty(), "Closed valve passed gas");
        valve.tick();
        valve.setSpeed(160);
        valve.tick();
        valve.tick();
        valve.setSpeed(0);
        valve.tick();
        helper.assertTrue(valve.getBlockState().getValue(PressurizedValveBlock.OPEN), "Valve lost setting when stopped");
        tick(line.pump, 1);
        helper.assertTrue(line.target.getGasInTank(0).getAmount() == 32, "Open valve did not pass gas");
        valve.setSpeed(-160);
        valve.tick();
        valve.tick();
        tick(line.pump, 1);
        helper.assertTrue(line.target.getGasInTank(0).getAmount() == 32, "Reverse drive failed to close valve");
        helper.setBlock(BASE.above(3), AtmosBlocks.ENCASED_PRESSURIZED_PIPE.getDefaultState()
            .setValue(PipeBlock.UP, true).setValue(PipeBlock.DOWN, true));
        tick(line.pump, 1);
        helper.assertTrue(line.target.getGasInTank(0).getAmount() == 64, "Encased pipe did not pass gas");
        helper.succeed();
    }

    private record Merge(Line first, PressurizedPumpBlockEntity second, IGasHandler secondSource, BlockPos join) {}

    private static Merge merge(GameTestHelper helper, GasStack secondGas) {
        Line first = line(helper);
        BlockPos join = BASE.above(3);
        BlockPos secondPos = join.east();
        BlockPos sourcePos = secondPos.east();
        helper.setBlock(sourcePos, AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(secondPos, AtmosBlocks.PRESSURIZED_PUMP.getDefaultState().setValue(PressurizedPumpBlock.FACING, Direction.WEST));
        PressurizedPumpBlockEntity second = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(secondPos));
        IGasHandler secondSource = handler(helper, sourcePos);
        secondSource.fill(secondGas, EXECUTE);
        tick(second, 1);
        return new Merge(first, second, secondSource, join);
    }

    @GameTest(template = TEMPLATE)
    public static void incompatibleGasesRuptureJunction(GameTestHelper helper) {
        GasStack oxygen = new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(OXYGEN), 1000);
        Merge merge = merge(helper, oxygen);
        merge.first.pump.setSpeed(128);
        tick(merge.first.pump, 3);
        helper.assertTrue(merge.first.target.getGasInTank(0).getAmount() == 32, "First gas did not establish flow");
        merge.second.setSpeed(128);
        tickTogether(merge.first.pump, merge.second);
        tickTogether(merge.first.pump, merge.second);
        helper.assertTrue(helper.getBlockState(merge.join).isAir(), "Incompatible arrivals did not rupture the junction");
        helper.assertItemEntityPresent(AtmosBlocks.PRESSURIZED_PIPE.asItem(), merge.join, 1);
        helper.assertTrue(merge.first.target.getGasInTank(0).getAmount() + merge.first.source.getGasInTank(0).getAmount() == 1000
            && merge.secondSource.getGasInTank(0).getAmount() == 1000, "Rupture lost or mixed gas");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void simultaneousIncompatibleArrivals(GameTestHelper helper) {
        GasStack oxygen = new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(OXYGEN), 1000);
        Merge merge = merge(helper, oxygen);
        merge.first.pump.setSpeed(128);
        tick(merge.first.pump, 1);
        merge.second.setSpeed(128);
        tickTogether(merge.first.pump, merge.second);
        tickTogether(merge.first.pump, merge.second);
        helper.assertTrue(helper.getBlockState(merge.join).isAir(), "Simultaneous arrivals did not rupture the junction");
        helper.assertTrue(merge.first.target.getGasInTank(0).isEmpty() && merge.first.source.getGasInTank(0).getAmount() == 1000
            && merge.secondSource.getGasInTank(0).getAmount() == 1000, "Gas transferred before the rupture");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void matchingGasesMergeThroughLoop(GameTestHelper helper) {
        GasStack air = new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(AIR), 1000);
        Merge merge = merge(helper, air);
        BlockPos join = merge.join;
        BlockState pipe = AtmosBlocks.PRESSURIZED_PIPE.getDefaultState();
        for (BlockPos pos : new BlockPos[]{join.north(), join.north().west(), join.north(2), join.north(2).west()}) {
            helper.setBlock(pos, pipe);
        }
        merge.first.pump.setSpeed(128);
        tick(merge.first.pump, 1);
        merge.second.setSpeed(128);
        tickTogether(merge.first.pump, merge.second);
        tickTogether(merge.first.pump, merge.second);
        helper.assertTrue(merge.first.target.getGasInTank(0).getAmount() == 64, "Both pumps should deliver on the same tick");
        helper.assertTrue(merge.first.source.getGasInTank(0).getAmount() == 968 && merge.secondSource.getGasInTank(0).getAmount() == 968,
            "One pump took the shared path from the other");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fixedPipeConnections(GameTestHelper helper) {
        BlockState pipe = AtmosBlocks.PRESSURIZED_PIPE.getDefaultState().setValue(PipeBlock.UP, true).setValue(PipeBlock.DOWN, true);
        helper.setBlock(BASE, pipe);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        BlockPos pos = helper.absolutePos(BASE);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false);
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        player.getMainHandItem().useOn(context);
        helper.assertTrue(helper.getBlockState(BASE).is(AtmosBlocks.GLASS_PRESSURIZED_PIPE.get()), "Wrench did not install the window");
        helper.setBlock(BASE.east(), pipe);
        helper.assertTrue(!helper.getBlockState(BASE).getValue(PipeBlock.EAST) && !helper.getBlockState(BASE.east()).getValue(PipeBlock.WEST),
            "Glass pipe accepted a side connection, glass " + helper.getBlockState(BASE) + ", neighbor " + helper.getBlockState(BASE.east()));
        player.getMainHandItem().useOn(context);
        helper.assertTrue(helper.getBlockState(BASE).is(AtmosBlocks.PRESSURIZED_PIPE.get()), "Wrench did not remove the window");

        BlockState encased = EncasedPressurizedPipeBlock.encasedState(pipe);
        helper.setBlock(BASE, encased);
        helper.setBlock(BASE.above(), pipe);
        helper.setBlock(BASE.east(), Blocks.AIR);
        helper.setBlock(BASE.east(), pipe);
        helper.assertTrue(helper.getBlockState(BASE) == encased && !helper.getBlockState(BASE.east()).getValue(PipeBlock.WEST),
            "Encasing did not freeze the connection mask, casing " + helper.getBlockState(BASE) + ", neighbor " + helper.getBlockState(BASE.east()));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void glassJunctionConnections(GameTestHelper helper) {
        BlockPos junction = BASE.above();
        BlockState pipe = AtmosBlocks.PRESSURIZED_PIPE.getDefaultState();
        helper.setBlock(junction, pipe);
        helper.setBlock(junction.west(), pipe);
        helper.setBlock(junction.east(), pipe);
        helper.setBlock(BASE, pipe);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        BlockPos pos = helper.absolutePos(junction);
        for (Direction select : new Direction[]{Direction.DOWN, Direction.EAST}) {
            Vec3 hitPoint = Vec3.atCenterOf(pos).relative(select, .25).relative(Direction.NORTH, .25);
            BlockHitResult hit = new BlockHitResult(hitPoint, Direction.NORTH, pos, false);
            UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
            player.getMainHandItem().useOn(context);
            BlockState glass = helper.getBlockState(junction);
            helper.assertTrue(glass.getBlock() instanceof GlassPressurizedPipeBlock, "Window replacement failed");
            for (Direction side : new Direction[]{Direction.WEST, Direction.EAST, Direction.DOWN}) {
                BlockState neighbor = helper.getBlockState(junction.relative(side));
                helper.assertTrue(neighbor.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side.getOpposite())),
                    "A straight pipe must retain its open end");
                helper.assertTrue(((PressurizedPipeBlock) glass.getBlock()).isOpenAt(glass, side) == (side.getAxis() == select.getAxis()),
                    "Glass pipe incorrectly joined on " + side);
            }
            player.getMainHandItem().useOn(context);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void sharedRelayBudget(GameTestHelper helper) {
        Line line = line(helper);
        helper.setBlock(BASE.above(3), AtmosBlocks.PRESSURIZED_PUMP.getDefaultState()
            .setValue(PressurizedPumpBlock.FACING, Direction.UP));
        helper.setBlock(BASE.above(4), AtmosBlocks.PRESSURIZED_PIPE.getDefaultState()
            .setValue(PipeBlock.UP, true).setValue(PipeBlock.DOWN, true).setValue(PipeBlock.EAST, true));
        helper.setBlock(BASE.above(5), AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(BASE.above(4).east(), AtmosBlocks.PRESSURIZED_VESSEL.get());
        PressurizedPumpBlockEntity relay = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE.above(3)));
        relay.tick();
        relay.setSpeed(16);
        line.pump.setSpeed(64);
        IGasHandler top = handler(helper, BASE.above(5));
        IGasHandler side = handler(helper, BASE.above(4).east());
        for (int i = 0; i < 24; i++) {
            tickTogether(line.pump, relay);
        }
        int before = top.getGasInTank(0).getAmount() + side.getGasInTank(0).getAmount();
        tickTogether(line.pump, relay);
        int after = top.getGasInTank(0).getAmount() + side.getGasInTank(0).getAmount();
        helper.assertTrue(after - before == 4, "Branches exceeded their shared 16 RPM relay budget: " + (after - before));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void sharedPumpDrawsFromBothTanks(GameTestHelper helper) {
        BlockPos junction = BASE.above();
        BlockPos side = junction.east();
        BlockPos pumpPos = junction.above();
        helper.setBlock(BASE, AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(side, AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(pumpPos.above(), AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(pumpPos, AtmosBlocks.PRESSURIZED_PUMP.getDefaultState().setValue(PressurizedPumpBlock.FACING, Direction.UP));
        helper.setBlock(junction, AtmosBlocks.PRESSURIZED_PIPE.getDefaultState().setValue(PipeBlock.EAST, true));
        IGasHandler first = handler(helper, BASE);
        IGasHandler second = handler(helper, side);
        IGasHandler target = handler(helper, pumpPos.above());
        GasStack oxygen = new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(OXYGEN), 1000);
        first.fill(oxygen, EXECUTE);
        second.fill(oxygen, EXECUTE);

        PressurizedPumpBlockEntity pump = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pumpPos));
        tick(pump, 1);
        pump.setSpeed(16);
        tick(pump, 10);
        helper.assertTrue(target.getGasInTank(0).isEmpty(), "Shared intake skipped travel time");
        tick(pump, 1);
        helper.assertTrue(first.getGasInTank(0).getAmount() == 998 && second.getGasInTank(0).getAmount() == 998
            && target.getGasInTank(0).getAmount() == 4, "Both intakes must share one 16 RPM pump budget");

        first.drain(Integer.MAX_VALUE, EXECUTE);
        first.fill(oxygen.copyWithAmount(1), EXECUTE);
        tick(pump, 1);
        helper.assertTrue(first.getGasInTank(0).isEmpty() && second.getGasInTank(0).getAmount() == 995
            && target.getGasInTank(0).getAmount() == 8, "Unused intake capacity was not redistributed");
        tick(pump, 1);
        helper.assertTrue(target.getGasInTank(0).getAmount() == 12, "Empty source interrupted the remaining established intake");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void sharedPumpRupturesIncompatibleIntake(GameTestHelper helper) {
        BlockPos junction = BASE.above();
        BlockPos side = junction.east();
        BlockPos pumpPos = junction.above();
        BlockPos outletPos = pumpPos.above();
        helper.setBlock(BASE, AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(side, AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(outletPos, AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(pumpPos, AtmosBlocks.PRESSURIZED_PUMP.getDefaultState().setValue(PressurizedPumpBlock.FACING, Direction.UP));
        helper.setBlock(junction, AtmosBlocks.PRESSURIZED_PIPE.getDefaultState().setValue(PipeBlock.EAST, true));
        IGasHandler first = handler(helper, BASE);
        IGasHandler second = handler(helper, side);
        IGasHandler target = handler(helper, outletPos);
        first.fill(new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(AIR), 1000), EXECUTE);
        second.fill(new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(OXYGEN), 1000), EXECUTE);

        PressurizedPumpBlockEntity pump = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pumpPos));
        tick(pump, 1);
        pump.setSpeed(16);
        tick(pump, 1);
        helper.assertTrue(helper.getBlockState(junction).isAir(), "Incompatible gases did not rupture the pump intake");
        helper.assertItemEntityPresent(AtmosBlocks.PRESSURIZED_PIPE.asItem(), junction, 1);
        helper.assertTrue(target.getGasInTank(0).isEmpty() && first.getGasInTank(0).getAmount() == 1000
            && second.getGasInTank(0).getAmount() == 1000, "Intake rupture removed gas from storage");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void glassFlowTravelsBeforeTransfer(GameTestHelper helper) {
        Line line = line(helper);
        BlockState glass = AtmosBlocks.GLASS_PRESSURIZED_PIPE.getDefaultState();
        helper.setBlock(BASE.above(), glass);
        helper.setBlock(BASE.above(3), glass);
        GlassPressurizedPipeBlockEntity intake = (GlassPressurizedPipeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE.above()));
        GlassPressurizedPipeBlockEntity outlet = (GlassPressurizedPipeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE.above(3)));
        line.source.drain(996, EXECUTE);
        line.pump.setSpeed(16);
        tick(line.pump, 1);
        helper.assertTrue(intake.leadingEdge(0) == 0 && intake.leadingEdge(1) > 0 && outlet.leadingEdge(1) == 0,
            "Gas should enter just the first glass pipe on the first tick");

        helper.runAfterDelay(12, () -> {
            helper.assertTrue(intake.leadingEdge(1) == 1 && outlet.leadingEdge(1) > 0 && outlet.leadingEdge(1) < 1,
                "The leading edge did not advance to the second window");
            helper.assertTrue(line.target.getGasInTank(0).isEmpty(), "The destination filled before arrival");
        });
        helper.runAfterDelay(19, () -> {
            helper.assertTrue(line.target.getGasInTank(0).getAmount() == 4, "Transfer changed the gas amount");
            helper.assertTrue(intake.trailingEdge(1) > 0 && intake.trailingEdge(1) < 1 && outlet.trailingEdge(1) == 0,
                "Gas should leave the intake before the outlet");
        });
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(outlet.trailingEdge(1) == 1, "The last gas never left the outlet");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void glassShowsCompetingIntakes(GameTestHelper helper) {
        BlockPos junction = BASE.above(2);
        BlockPos pumpPos = junction.above();
        BlockState glass = AtmosBlocks.GLASS_PRESSURIZED_PIPE.getDefaultState();
        helper.setBlock(BASE, AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(junction.east(2), AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(BASE.above(), glass);
        helper.setBlock(junction.east(), glass.setValue(PipeBlock.UP, false).setValue(PipeBlock.DOWN, false)
            .setValue(PipeBlock.EAST, true).setValue(PipeBlock.WEST, true));
        helper.setBlock(pumpPos, AtmosBlocks.PRESSURIZED_PUMP.getDefaultState().setValue(PressurizedPumpBlock.FACING, Direction.UP));
        helper.setBlock(junction, AtmosBlocks.PRESSURIZED_PIPE.getDefaultState().setValue(PipeBlock.EAST, true));

        IGasHandler first = handler(helper, BASE);
        IGasHandler second = handler(helper, junction.east(2));
        first.fill(new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(AIR), 1000), EXECUTE);
        second.fill(new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(OXYGEN), 1000), EXECUTE);
        PressurizedPumpBlockEntity pump = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pumpPos));
        tick(pump, 1);
        pump.setSpeed(16);
        tick(pump, 1);

        GlassPressurizedPipeBlockEntity vertical = (GlassPressurizedPipeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE.above()));
        GlassPressurizedPipeBlockEntity horizontal = (GlassPressurizedPipeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(junction.east()));
        helper.assertTrue(vertical.leadingEdge(1) > 0 && horizontal.leadingEdge(1) > 0, "Both intake fronts should be visible before contact");
        helper.assertTrue(vertical.getUpdateTag(helper.getLevel().registryAccess()).getInt("Color") == first.getGasInTank(0).getGasHolder().value().color()
            && horizontal.getUpdateTag(helper.getLevel().registryAccess()).getInt("Color") == second.getGasInTank(0).getGasHolder().value().color(),
            "The glass pipes should show their own source colors");
        tick(pump, 4);
        helper.assertTrue(helper.getBlockState(junction).is(AtmosBlocks.PRESSURIZED_PIPE.get()), "The fronts arrived too early");
        tick(pump, 1);
        helper.assertTrue(helper.getBlockState(junction).isAir(), "The fronts did not collide");
        helper.assertTrue(first.getGasInTank(0).getAmount() == 1000 && second.getGasInTank(0).getAmount() == 1000, "The collision drained gas");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void glassShowsPoweredOpenEnd(GameTestHelper helper) {
        Line line = line(helper);
        helper.setBlock(BASE.above(4), Blocks.AIR);
        helper.setBlock(BASE.above(3), AtmosBlocks.GLASS_PRESSURIZED_PIPE.getDefaultState());
        GlassPressurizedPipeBlockEntity glass = (GlassPressurizedPipeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE.above(3)));
        line.pump.setSpeed(16);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(glass.leadingEdge(1) == 1 && glass.trailingEdge(1) == 0, "Gas vanished at an open outlet");
            helper.assertTrue(line.source.getGasInTank(0).getAmount() == 1000, "An open outlet drained storage");
            line.pump.setSpeed(0);
        });
        helper.runAfterDelay(65, () -> {
            helper.assertTrue(glass.trailingEdge(1) == 1, "The open line stayed visible after the pump stopped");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void glassFlowSurvivesRupture(GameTestHelper helper) {
        checkRupture(helper, false);
    }

    @GameTest(template = TEMPLATE)
    public static void unequalGlassBranchesRupture(GameTestHelper helper) {
        checkRupture(helper, true);
    }

    private static void checkRupture(GameTestHelper helper, boolean longerIntake) {
        BlockPos junction = BASE.east(3);
        BlockState glass = AtmosBlocks.GLASS_PRESSURIZED_PIPE.getDefaultState().setValue(PipeBlock.UP, false)
            .setValue(PipeBlock.DOWN, false).setValue(PipeBlock.EAST, true).setValue(PipeBlock.WEST, true);
        BlockState tee = AtmosBlocks.PRESSURIZED_PIPE.getDefaultState().setValue(PipeBlock.DOWN, false)
            .setValue(PipeBlock.EAST, true).setValue(PipeBlock.WEST, true);
        helper.setBlock(junction.above(), AtmosBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(junction, tee);
        for (Direction direction : new Direction[]{Direction.EAST, Direction.WEST}) {
            boolean extraPipe = longerIntake && direction == Direction.WEST;
            BlockPos source = junction.relative(direction, extraPipe ? 4 : 3);
            helper.setBlock(source, AtmosBlocks.PRESSURIZED_TANK.get());
            if (extraPipe)
                helper.setBlock(junction.west(3), glass);
            helper.setBlock(junction.relative(direction, 2), AtmosBlocks.PRESSURIZED_PUMP.getDefaultState()
                .setValue(PressurizedPumpBlock.FACING, direction.getOpposite()));
            helper.setBlock(junction.relative(direction), glass);
            GasStack gas = new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY)
                .getHolderOrThrow(direction == Direction.EAST ? OXYGEN : AIR), 1000);
            handler(helper, source).fill(gas, EXECUTE);
        }
        PressurizedPumpBlockEntity first = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(junction.west(2)));
        PressurizedPumpBlockEntity second = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(junction.east(2)));
        tickTogether(first, second);
        first.setSpeed(16);
        second.setSpeed(16);
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(helper.getBlockState(junction).isAir(), "The junction did not rupture");
            for (BlockPos pos : new BlockPos[]{junction.west(), junction.east()}) {
                GlassPressurizedPipeBlockEntity pipe = (GlassPressurizedPipeBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
                helper.assertTrue(pipe.leadingEdge(1) == 1 && pipe.trailingEdge(1) == 0, "The rupture cleared a powered branch");
            }
            helper.setBlock(junction, tee);
            tickTogether(first, second);
            helper.assertTrue(helper.getBlockState(junction).isAir(), "Reconnecting the two pressurized branches did not rupture the junction");
            helper.succeed();
        });
    }

    private static IGasHandler handler(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(GAS_HANDLER_BLOCK, helper.absolutePos(pos), null);
    }

    private static void tickTogether(PressurizedPumpBlockEntity first, PressurizedPumpBlockEntity second) {
        first.tick();
        second.tick();
        GasPipeFlows.finishTick((ServerLevel) first.getLevel());
    }
}
