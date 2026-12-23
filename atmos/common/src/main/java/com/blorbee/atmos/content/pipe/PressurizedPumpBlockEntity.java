package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.api.gas.GasStack;
import com.blorbee.atmos.api.storage.IGasHandler;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import static com.blorbee.atmos.api.storage.IGasHandler.Action.EXECUTE;
import static com.blorbee.atmos.api.storage.IGasHandler.Action.SIMULATE;

public class PressurizedPumpBlockEntity extends KineticBlockEntity {
    private record Outlet(BlockPos pos, Direction side, List<GasPipeRoute.Step> prefix, float rpm) {}
    private record Intake(IGasHandler handler, ResourceLocation gas, List<GasPipeRoute.Step> prefix) {}
    private record Route(List<GasPipeRoute.Step> steps, IGasHandler source, IGasHandler target, ResourceLocation gas, float progress, float rpm) {}
    private record FlowPath(ResourceLocation gas, List<GasPipeRoute.Step> steps) {}
    private record Supply(IGasHandler source, Map<IGasHandler, Route> targets) {}

    private final Map<FlowPath, Float> progress = new HashMap<>();
    private final List<Route> routes = new ArrayList<>();
    private List<Intake> intakes = List.of();
    private int firstIntake;
    private Direction front;
    private ResourceLocation gas;
    private float credit;
    private final Map<BlockPos, Float> relayCredit = new HashMap<>();

    public PressurizedPumpBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();

        if (level instanceof ServerLevel server)
            GasPipeFlows.queue(server, this);
    }

    boolean prepareFlow(Map<BlockPos, Set<ResourceLocation>> arrivals) {
        routes.clear();

        float rpm = Math.abs(getSpeed());
        Direction facing = getBlockState().getValue(PressurizedPumpBlock.FACING);

        int range = FluidPropagator.getPumpRange();
        if (front != facing)
            resetFlow();

        intakes = rpm == 0 ? List.of() : findIntakes(facing, range);
        if (intakes.isEmpty()) {
            resetFlow();
            return false;
        }

        ResourceLocation selected = gas != null && intakes.stream().anyMatch(intake -> intake.gas.equals(gas)) ? gas : intakes.getFirst().gas;
        if (!selected.equals(gas)) {
            progress.clear();
            relayCredit.clear();
            credit = 0;
            firstIntake = 0;
        }

        front = facing;
        gas = selected;
        Set<BlockPos> visited = new HashSet<>();

        for (Intake intake : intakes) {
            for (GasPipeRoute.Step step : intake.prefix) {
                visited.add(step.pos());
            }
        }

        for (Intake intake : intakes) {
            if (!intake.gas.equals(gas))
                addRoute(intake, intake.prefix.subList(0, intake.prefix.size() - 1), null, rpm, arrivals);
        }

        Queue<Outlet> outlets = new ArrayDeque<>();
        outlets.add(new Outlet(worldPosition, facing, List.of(), rpm));

        while (!outlets.isEmpty()) {
            Outlet outlet = outlets.remove();

            for (GasPipeRoute route : GasPipeRoute.trace(level, outlet.pos, outlet.side, range, visited)) {
                List<GasPipeRoute.Step> path = new ArrayList<>(outlet.prefix);
                path.addAll(route.steps());

                if (route.endpoint() != null && level.getBlockEntity(route.endpoint()) instanceof PressurizedPumpBlockEntity relay) {
                    Direction relayFront = relay.getBlockState().getValue(PressurizedPumpBlock.FACING);
                    if (relayFront.getOpposite() == route.face() && relay.getSpeed() != 0 && visited.add(route.endpoint())) {
                        path.add(new GasPipeRoute.Step(route.endpoint(), route.face()));
                        outlets.add(new Outlet(route.endpoint(), relayFront, path, Math.min(outlet.rpm, Math.abs(relay.getSpeed()))));
                    }
                } else {
                    addRoute(path, route.handler(level), outlet.rpm, arrivals);
                }
            }

            addRoute(outlet.prefix, null, outlet.rpm, arrivals);
        }

        return true;
    }

    private List<Intake> findIntakes(Direction facing, int range) {
        Set<BlockPos> visited = new HashSet<>();
        visited.add(worldPosition);
        List<Intake> supplied = new ArrayList<>();
        Set<IGasHandler> seen = Collections.newSetFromMap(new IdentityHashMap<>());

        for (GasPipeRoute route : GasPipeRoute.trace(level, worldPosition, facing.getOpposite(), range, visited)) {
            IGasHandler handler = route.handler(level);
            if (handler == null || !seen.add(handler))
                continue;

            GasStack sample = handler.drain(1, SIMULATE);
            if (sample.isEmpty())
                continue;

            List<GasPipeRoute.Step> prefix = new ArrayList<>();
            BlockPos from = route.endpoint();
            for (GasPipeRoute.Step step : route.steps().reversed()) {
                prefix.add(new GasPipeRoute.Step(step.pos(), Direction.fromDelta(
                    from.getX() - step.pos().getX(), from.getY() - step.pos().getY(), from.getZ() - step.pos().getZ())));
                from = step.pos();
            }

            prefix.add(new GasPipeRoute.Step(worldPosition, facing.getOpposite()));
            supplied.add(new Intake(handler, sample.getId(), prefix));
        }

        return supplied;
    }

    private void addRoute(List<GasPipeRoute.Step> downstream, IGasHandler target, float rpm, Map<BlockPos, Set<ResourceLocation>> arrivals) {
        for (Intake intake : intakes) {
            if (!intake.gas.equals(gas))
                continue;

            List<GasPipeRoute.Step> path = new ArrayList<>(intake.prefix);
            path.addAll(downstream);
            addRoute(intake, path, target, rpm, arrivals);
        }
    }

    private void addRoute(Intake intake, List<GasPipeRoute.Step> path, IGasHandler target, float rpm, Map<BlockPos, Set<ResourceLocation>> arrivals) {
        float previous = 0;
        for (int i = path.size(); i > 0; i--) {
            Float shared = progress.get(new FlowPath(intake.gas, path.subList(0, i)));
            if (shared != null) {
                previous = shared;
                break;
            }
        }

        float advanced = Math.min(path.size(), previous + Math.min(1, 1 / 16f + rpm / 128f));
        routes.add(new Route(path, intake.handler, target, intake.gas, advanced, rpm));
        for (int i = 0; i < Math.ceil(advanced); i++) {
            GasPipeRoute.Step step = path.get(i);
            arrivals.computeIfAbsent(step.pos(), ignored -> new HashSet<>()).add(intake.gas);
        }
    }

    void finishFlow(Map<BlockPos, ResourceLocation> winners, Set<BlockPos> disputed, Map<BlockPos, Set<ResourceLocation>> contacts,
                    Map<BlockPos, ResourceLocation> reached, Map<BlockPos, GasPipeFlows.Flow> moving) {
        progress.clear();
        Map<IGasHandler, Map<IGasHandler, Route>> targetsBySource = new IdentityHashMap<>();
        Set<IGasHandler> sourceHandlers = Collections.newSetFromMap(new IdentityHashMap<>());

        for (Intake intake : intakes) {
            sourceHandlers.add(intake.handler);
        }

        for (Route route : routes) {
            float advanced = route.progress;
            for (int i = 0; i < Math.ceil(advanced); i++) {
                GasPipeRoute.Step step = route.steps.get(i);
                if (disputed.contains(step.pos()))
                    contacts.computeIfAbsent(step.pos(), ignored -> new HashSet<>()).add(route.gas);

                if (!route.gas.equals(winners.get(step.pos()))) {
                    advanced = i;
                    break;
                }

                reached.put(step.pos(), route.gas);
                progress.merge(new FlowPath(route.gas, route.steps.subList(0, i + 1)), Math.min(i + 1, advanced), Math::max);
            }

            if (advanced == route.steps.size() && route.target != null && !sourceHandlers.contains(route.target)) {
                targetsBySource.computeIfAbsent(route.source, ignored -> new IdentityHashMap<>())
                    .merge(route.target, route, (first, second) -> first.rpm >= second.rpm ? first : second);
            }
        }

        List<Supply> supplies = new ArrayList<>();
        for (Intake intake : intakes) {
            Map<IGasHandler, Route> targets = targetsBySource.get(intake.handler);
            if (targets != null)
                supplies.add(new Supply(intake.handler, targets));
        }

        if (supplies.isEmpty())
            credit = 0;
        else
            transfer(supplies, moving);

        routes.clear();
        intakes = List.of();
    }

    private void resetFlow() {
        intakes = List.of();
        front = null;
        gas = null;
        credit = 0;
        firstIntake = 0;
        progress.clear();
        relayCredit.clear();
    }

    private void transfer(List<Supply> supplies, Map<BlockPos, GasPipeFlows.Flow> moving) {
        Set<IGasHandler> destinations = Collections.newSetFromMap(new IdentityHashMap<>());
        float routeSpeed = 0;
        for (Supply supply : supplies) {
            destinations.addAll(supply.targets.keySet());
            for (Route route : supply.targets.values()) {
                routeSpeed = Math.max(routeSpeed, route.rpm);
            }
        }

        float rate = Math.abs(getSpeed()) * .25f;
        if (destinations.size() == 1)
            rate = Math.min(rate, routeSpeed * .25f);

        credit += rate;
        int remaining = (int) credit;
        credit -= remaining;
        Map<BlockPos, Integer> relayBudgets = destinations.size() > 1 || supplies.size() > 1
            ? relayBudgets(supplies) : new HashMap<>();

        relayCredit.keySet().retainAll(relayBudgets.keySet());
        if (remaining == 0)
            return;

        Collections.rotate(supplies, -Math.floorMod(firstIntake, supplies.size()));
        if (remaining % supplies.size() != 0)
            firstIntake++;

        while (remaining > 0 && !supplies.isEmpty()) {
            int before = remaining;
            int count = supplies.size();
            List<Supply> available = new ArrayList<>();

            for (Supply supply : supplies) {
                int share = remaining / count + (remaining % count == 0 ? 0 : 1);
                count--;
                if (share == 0)
                    break;

                int moved = transferFrom(supply, share, relayBudgets, moving);
                remaining -= moved;
                if (moved == share)
                    available.add(supply);
            }

            if (remaining == before)
                break;

            supplies = available;
        }
    }

    private Map<BlockPos, Integer> relayBudgets(List<Supply> supplies) {
        Map<BlockPos, Integer> budgets = new HashMap<>();
        for (Supply supply : supplies) {
            for (Route route : supply.targets.values()) {
                for (GasPipeRoute.Step step : route.steps) {
                    if (!step.pos().equals(worldPosition) && level.getBlockEntity(step.pos()) instanceof PressurizedPumpBlockEntity relay) {
                        budgets.computeIfAbsent(step.pos(), pos -> {
                            float available = relayCredit.getOrDefault(pos, 0f) + Math.abs(relay.getSpeed()) * .25f;
                            int whole = (int) available;

                            relayCredit.put(pos, available - whole);
                            return whole;
                        });
                    }
                }
            }
        }
        return budgets;
    }

    private int transferFrom(Supply supply, int budget, Map<BlockPos, Integer> relayBudgets, Map<BlockPos, GasPipeFlows.Flow> moving) {
        GasStack sample = supply.source.drain(budget, SIMULATE);
        if (sample.isEmpty() || !sample.is(gas))
            return 0;

        List<GasPipeTransfer.Output> outputs = new ArrayList<>();
        supply.targets.forEach((target, route) -> {
            int fill = target.fill(sample, SIMULATE);
            if (fill <= 0)
                return;

            List<BlockPos> relays = route.steps.stream().map(GasPipeRoute.Step::pos).filter(relayBudgets::containsKey).toList();
            outputs.add(new GasPipeTransfer.Output(target, fill, relays));
        });

        GasPipeTransfer.Result result = GasPipeTransfer.distribute(supply.source, sample, outputs, relayBudgets);
        for (IGasHandler target : result.supplied()) {
            for (GasPipeRoute.Step step : supply.targets.get(target).steps) {
                moving.put(step.pos(), new GasPipeFlows.Flow(gas, step.incoming()));
            }
        }

        return result.transferred();
    }
}
