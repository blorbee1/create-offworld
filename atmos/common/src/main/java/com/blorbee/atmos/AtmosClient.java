package com.blorbee.atmos;

import com.blorbee.atmos.registry.AtmosPartialModels;

public final class AtmosClient {
    public static void init() {
        AtmosPartialModels.register();
    }
}
