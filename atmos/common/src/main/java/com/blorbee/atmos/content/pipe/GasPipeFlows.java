package com.blorbee.atmos.content.pipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public class GasPipeFlows {
    record Flow(ResourceLocation gas, Direction direction, float progress, float speed, int distance) {}
    record Contact(ResourceLocation gas, BlockPos next) {}

    private static final Map<ServerLevel, GasPipeFlows> LEVELS = new WeakHashMap<>();
    private final Map<BlockPos, PressurizedPumpBlockEntity> pumps = new LinkedHashMap<>();
    private Map<BlockPos, ResourceLocation> previous = Map.of();
    private Set<BlockPos> visible = Set.of();

    static void queue(ServerLevel level, PressurizedPumpBlockEntity pump) {
        LEVELS.computeIfAbsent(level, ignored -> new GasPipeFlows()).pumps.put(pump.getBlockPos(), pump);
    }

    public static void finishTick(ServerLevel level) {
        GasPipeFlows network = LEVELS.get(level);
        if (network != null)
            network.update(level);
    }

    private void update(ServerLevel level) {
        Map<BlockPos, Set<ResourceLocation>> arrivals = new HashMap<>();
        List<PressurizedPumpBlockEntity> active = new ArrayList<>();
        for (PressurizedPumpBlockEntity pump : pumps.values()) {
            if (!pump.isRemoved() && pump.prepareFlow(arrivals))
                active.add(pump);
        }
        pumps.clear();

        Map<BlockPos, ResourceLocation> winners = new HashMap<>();
        Set<BlockPos> disputed = new HashSet<>();
        arrivals.forEach((pos, contenders) -> {
            if (contenders.size() > 1 && level.getBlockState(pos).getBlock() instanceof PressurizedPipeBlock) {
                disputed.add(pos);
                return;
            }

            ResourceLocation existing = previous.get(pos);
            winners.put(pos, existing != null && contenders.contains(existing) ? existing : contenders.iterator().next());
        });

        Map<BlockPos, Set<Contact>> contacts = new HashMap<>();
        Map<BlockPos, ResourceLocation> reached = new HashMap<>();
        Map<BlockPos, Flow> moving = new HashMap<>();
        for (PressurizedPumpBlockEntity pump : active) {
            pump.finishFlow(winners, disputed, contacts, reached, moving);
        }

        for (BlockPos pos : ruptures(level, contacts)) {
            if (level.getBlockState(pos).getBlock() instanceof PressurizedPipeBlock && level.destroyBlock(pos, true)) {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .8f, 1.2f);
                level.sendParticles(ParticleTypes.CLOUD, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 8, .2, .2, .2, .04);
            }
        }

        for (BlockPos pos : visible) {
            if (!moving.containsKey(pos))
                updateGlass(level, pos, null);
        }

        moving.forEach((pos, flow) -> updateGlass(level, pos, flow));
        visible = moving.keySet();
        previous = reached;
    }

    private static Set<BlockPos> ruptures(ServerLevel level, Map<BlockPos, Set<Contact>> contacts) {
        Set<BlockPos> ruptures = new HashSet<>();
        contacts.forEach((pos, fronts) -> {
            if (fronts.stream().map(Contact::gas).distinct().count() > 1)
                ruptures.add(pos);
        });

        for (Map.Entry<BlockPos, Set<Contact>> entry : contacts.entrySet()) {
            BlockPos pos = entry.getKey();
            for (Contact front : entry.getValue()) {
                BlockPos next = front.next();
                if (next == null || ruptures.contains(pos) || ruptures.contains(next))
                    continue;

                for (Contact other : contacts.getOrDefault(next, Set.of())) {
                    if (!pos.equals(other.next()) || front.gas().equals(other.gas()))
                        continue;

                    int connections = connections(level, pos);
                    int otherConnections = connections(level, next);
                    ruptures.add(connections > otherConnections || connections == otherConnections && pos.compareTo(next) < 0 ? pos : next);

                    break;
                }
            }
        }

        return ruptures;
    }

    private static int connections(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof PressurizedPipeBlock pipe))
            return 0;

        int count = 0;
        for (Direction side : Direction.values()) {
            if (pipe.isOpenAt(state, side))
                count++;
        }

        return count;
    }

    private static void updateGlass(ServerLevel level, BlockPos pos, Flow flow) {
        if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof GlassPressurizedPipeBlockEntity glass)
            glass.setFlow(flow);
    }
}
