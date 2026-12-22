package com.blorbee.cosmos.data;

import com.blorbee.cosmos.Cosmos;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class CosmosDatagen {
    public static void gatherDataHighPriority(GatherDataEvent event) {
        if (!event.getMods().contains(Cosmos.MOD_ID))
            return;


    }
}
