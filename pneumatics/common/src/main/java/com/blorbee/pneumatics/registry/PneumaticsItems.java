package com.blorbee.pneumatics.registry;

import com.blorbee.pneumatics.Pneumatics;
import com.blorbee.pneumatics.content.canister.GasCanisterItem;
import com.tterrag.registrate.util.entry.ItemEntry;

public final class PneumaticsItems {
    public static final ItemEntry<GasCanisterItem> GAS_CANISTER = Pneumatics.getRegistrate()
        .item("gas_canister", GasCanisterItem::new)
        .lang("Gas Canister")
        .model((ctx, provider) ->
            provider.generated(ctx::getEntry, Pneumatics.id("item/gas_canister"), Pneumatics.id("item/gas_canister_window")))
        .color(() -> () -> GasCanisterItem::color)
        .register();

    public static void register() {}
}
