package com.blorbee.atmos.mixin;

import com.blorbee.atmos.client.SectionBanner;
import com.blorbee.atmos.registry.AtmosCreativeTab;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteTicker;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Adapted from Simulated's creative_tab_sections mixins (MIT, see Simulated-LICENSE.txt).
@Mixin(SpriteContents.class)
public abstract class SpriteContentsMixin {
    @Shadow
    public abstract ResourceLocation name();

    @Inject(method = "createTicker", at = @At("RETURN"))
    private void atmos$identifyBanner(CallbackInfoReturnable<SpriteTicker> cir) {
        if (cir.getReturnValue() instanceof SectionBanner.Ticker ticker && AtmosCreativeTab.isBanner(name()))
            ticker.atmos$setBanner(name());
    }
}
