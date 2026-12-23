package com.blorbee.atmos.data;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.registry.AtmosTags;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class AtmosDatagen {
    public static void gatherDataHighPriority(GatherDataEvent event) {
        if (!event.getMods().contains(Atmos.MOD_ID))
            return;

        AtmosTags.addGenerators();
    }
}
