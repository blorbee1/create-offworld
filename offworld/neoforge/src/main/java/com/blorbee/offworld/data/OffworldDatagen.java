package com.blorbee.offworld.data;

import com.blorbee.offworld.Offworld;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class OffworldDatagen {
    public static void gatherDataHighPriority(GatherDataEvent event) {
        if (!event.getMods().contains(Offworld.MOD_ID))
            return;


    }
}
