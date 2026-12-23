package com.blorbee.pneumatics;

import com.blorbee.pneumatics.api.gas.GasStack;
import com.blorbee.pneumatics.api.storage.IGasHandler;
import com.blorbee.pneumatics.content.pipe.PressurizedPumpBlock;
import com.blorbee.pneumatics.content.pipe.PressurizedPumpBlockEntity;
import com.blorbee.pneumatics.registry.PneumaticsBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.FluidPropagator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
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

import static com.blorbee.pneumatics.api.PneumaticsCapabilities.GAS_HANDLER_BLOCK;
import static com.blorbee.pneumatics.api.storage.IGasHandler.Action.EXECUTE;
import static com.blorbee.pneumatics.registry.PneumaticsGases.*;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class PressurizedPumpTests {
    private static final String TEMPLATE = "village/plains/plains_lamp_1";
    private static final BlockPos BASE = new BlockPos(1, 1, 1);

    private record Line(IGasHandler source, IGasHandler target, PressurizedPumpBlockEntity pump, GasStack air) {}

    private static Line line(GameTestHelper helper) {
        helper.setBlock(BASE, PneumaticsBlocks.PRESSURIZED_TANK.get());
        helper.setBlock(BASE.above(4), PneumaticsBlocks.PRESSURIZED_TANK.get());
        BlockState pipe = PneumaticsBlocks.PRESSURIZED_PIPE.getDefaultState().setValue(PipeBlock.DOWN, true).setValue(PipeBlock.UP, true);
        helper.setBlock(BASE.above(), pipe);
        helper.setBlock(BASE.above(3), pipe);
        helper.setBlock(BASE.above(2), PneumaticsBlocks.PRESSURIZED_PUMP.getDefaultState().setValue(PressurizedPumpBlock.FACING, Direction.UP));
        IGasHandler source = helper.getLevel().getCapability(GAS_HANDLER_BLOCK, helper.absolutePos(BASE), Direction.UP);
        IGasHandler target = helper.getLevel().getCapability(GAS_HANDLER_BLOCK, helper.absolutePos(BASE.above(4)), Direction.DOWN);
        var pump = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BASE.above(2)));
        GasStack air = new GasStack(helper.getLevel().registryAccess().registryOrThrow(REGISTRY).getHolderOrThrow(AIR), 1000);
        source.fill(air, EXECUTE);
        pump.tick();
        helper.assertTrue(target.getGasInTank(0).isEmpty(), "Passive transfer");
        return new Line(source, target, pump, air);
    }

    private static void tick(PressurizedPumpBlockEntity pump, int count) {
        for (int i = 0; i < count; i++) {
            pump.tick();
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
        line.pump.tick();
        helper.assertTrue(line.target.getGasInTank(0).getAmount() == 1, "Lost fractional credit");
        line.pump.setSpeed(-64);
        line.pump.tick();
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
        line.pump.tick();
        helper.assertTrue(line.source.getGasInTank(0).getAmount() == 977, "Did not resume at normal speed");
        helper.setBlock(BASE.above(), Blocks.AIR);
        line.pump.tick();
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
        line.pump.tick();
        helper.assertTrue(line.target.getGasInTank(0).getAmount() == 32, "Compatible output did not reopen");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pipeBend(GameTestHelper helper) {
        Line line = line(helper);
        line.pump.setSpeed(32);
        helper.setBlock(BASE.above(4), Blocks.AIR);
        BlockPos end = BASE.above(3).east();
        helper.setBlock(end, PneumaticsBlocks.PRESSURIZED_VESSEL.get());
        tick(line.pump, 10);
        IGasHandler vessel = helper.getLevel().getCapability(GAS_HANDLER_BLOCK, helper.absolutePos(end), Direction.WEST);
        helper.assertTrue(vessel.getGasInTank(0).getAmount() == 8, "Pipe did not turn into vessel");
        helper.setBlock(end, Blocks.AIR);
        line.pump.tick();
        helper.assertTrue(line.source.getGasInTank(0).getAmount() == 992, "Open pipe consumed gas");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pumpRange(GameTestHelper helper) {
        Line line = line(helper);
        int range = FluidPropagator.getPumpRange();
        BlockState pipe = PneumaticsBlocks.PRESSURIZED_PIPE.getDefaultState().setValue(PipeBlock.DOWN, true).setValue(PipeBlock.UP, true);
        BlockPos pump = BASE.above(2);
        for (int i = 2; i <= range + 1; i++) {
            helper.setBlock(pump.above(i), pipe);
        }
        helper.setBlock(pump.above(range + 2), PneumaticsBlocks.PRESSURIZED_TANK.get());
        line.pump.setSpeed(64);
        tick(line.pump, 2 * (range + 4));
        helper.assertTrue(GasStack.matches(line.source.getGasInTank(0), line.air), "Exceeded pump range");

        BlockPos relayPos = pump.above(range + 1);
        helper.setBlock(relayPos, PneumaticsBlocks.PRESSURIZED_PUMP.getDefaultState()
            .setValue(PressurizedPumpBlock.FACING, Direction.UP));
        PressurizedPumpBlockEntity relay = (PressurizedPumpBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relayPos));
        tick(line.pump, 4);
        helper.assertTrue(GasStack.matches(line.source.getGasInTank(0), line.air), "Used unpowered relay");
        relay.setSpeed(16);
        tick(line.pump, 5);
        IGasHandler target = helper.getLevel().getCapability(GAS_HANDLER_BLOCK, helper.absolutePos(relayPos.above()), Direction.DOWN);
        helper.assertTrue(target.getGasInTank(0).getAmount() == 0, "Skipped relay travel time");
        line.pump.tick();
        helper.assertTrue(target.getGasInTank(0).getAmount() == 4 && line.source.getGasInTank(0).getAmount() == 996,
            "Powered relay did not extend the route at its own rate");
        helper.succeed();
    }
}
