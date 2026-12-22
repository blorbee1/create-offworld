package com.blorbee.pneumatics.data;

import com.blorbee.pneumatics.Pneumatics;
import com.blorbee.pneumatics.registry.PneumaticsTags;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class PneumaticsDatagen {
    public static void gatherDataHighPriority(GatherDataEvent event) {
        if (!event.getMods().contains(Pneumatics.MOD_ID))
            return;

        PneumaticsTags.addGenerators();
    }
}
