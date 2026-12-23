package com.blorbee.atmos.content.pipe;

import com.blorbee.atmos.api.gas.GasStack;
import com.blorbee.atmos.api.storage.IGasHandler;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.blorbee.atmos.api.storage.IGasHandler.Action.EXECUTE;

class GasPipeTransfer {
    record Output(IGasHandler handler, int room, List<BlockPos> relays) {}
    record Result(int transferred, Set<IGasHandler> supplied) {}

    static Result distribute(IGasHandler source, GasStack sample, List<Output> outputs, Map<BlockPos, Integer> relayBudgets) {
        Set<IGasHandler> supplied = Collections.newSetFromMap(new IdentityHashMap<>());
        int remaining = sample.getAmount();

        while (remaining > 0 && !outputs.isEmpty()) {
            int before = remaining;
            List<Output> next = new ArrayList<>();
            Map<BlockPos, Integer> downstream = new HashMap<>();
            for (Output output : outputs) {
                for (BlockPos relay : output.relays) {
                    downstream.merge(relay, 1, Integer::sum);
                }
            }

            outputs.sort(Comparator.comparingInt(Output::room));
            int count = outputs.size();
            for (Output output : outputs) {
                int share = Math.min(output.room, ceilingShare(remaining, count--));
                for (BlockPos relay : output.relays) {
                    share = Math.min(share, ceilingShare(relayBudgets.get(relay), downstream.get(relay)));
                    downstream.compute(relay, (pos, pending) -> pending - 1);
                }

                int filled = 0;
                if (share > 0) {
                    GasStack moved = source.drain(sample.copyWithAmount(share), EXECUTE);
                    if (moved.isEmpty())
                        return new Result(sample.getAmount() - remaining, supplied);

                    filled = output.handler.fill(moved, EXECUTE);
                    if (filled < moved.getAmount())
                        source.fill(moved.copyWithAmount(moved.getAmount() - filled), EXECUTE);

                    if (filled > 0)
                        supplied.add(output.handler);

                    remaining -= filled;
                    for (BlockPos relay : output.relays) {
                        relayBudgets.merge(relay, -filled, Integer::sum);
                    }
                }

                if ((share == 0 || filled == share) && filled < output.room && output.relays.stream().allMatch(relay -> relayBudgets.get(relay) > 0))
                    next.add(new Output(output.handler, output.room - filled, output.relays));
            }

            if (before == remaining)
                break;

            outputs = next;
        }

        return new Result(sample.getAmount() - remaining, supplied);
    }

    private static int ceilingShare(int amount, int count) {
        return amount / count + (amount % count == 0 ? 0 : 1);
    }
}
