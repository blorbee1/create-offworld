package com.blorbee.atmos.registry;

import com.blorbee.atmos.Atmos;
import com.blorbee.atmos.content.canister.GasCanisterItem;
import com.tterrag.registrate.util.entry.ItemEntry;

public final class AtmosItems {
    public static final ItemEntry<GasCanisterItem> GAS_CANISTER = Atmos.getRegistrate()
        .item("gas_canister", GasCanisterItem::new)
        .lang("Gas Canister")
        .model((ctx, provider) ->
            provider.generated(ctx::getEntry, Atmos.id("item/gas_canister"), Atmos.id("item/gas_canister_window")))
        .color(() -> () -> GasCanisterItem::color)
        .register();

    public static void register() {}
}
