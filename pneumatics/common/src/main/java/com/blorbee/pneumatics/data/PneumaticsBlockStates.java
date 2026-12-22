package com.blorbee.pneumatics.data;

import com.blorbee.pneumatics.content.tank.PressurizedTankBlock;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public final class PneumaticsBlockStates {
    public static void tank(DataGenContext<Block, PressurizedTankBlock> ctx, RegistrateBlockstateProvider provider) {
        var model = provider.models().withExistingParent(ctx.getName(), ResourceLocation.withDefaultNamespace("block/block"))
            .texture("frame", provider.blockTexture(ctx.getEntry()))
            .texture("particle", "#frame");

        model.element().from(0, 0, 0).to(16, 4, 16).textureAll("#frame").end();
        model.element().from(0, 12, 0).to(16, 16, 16).textureAll("#frame").end();
        for (int x : new int[]{0, 14}) {
            for (int z : new int[]{0, 14}) {
                model.element().from(x, 4, z).to(x + 2, 12, z + 2).textureAll("#frame").end();
            }
        }

        provider.simpleBlock(ctx.getEntry(), model);
    }
}
