package com.blorbee.pneumatics.mixin;

import com.blorbee.pneumatics.client.SectionBanner;
import com.blorbee.pneumatics.registry.PneumaticsCreativeTab;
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
    private void pneumatics$identifyBanner(CallbackInfoReturnable<SpriteTicker> cir) {
        if (cir.getReturnValue() instanceof SectionBanner.Ticker ticker && PneumaticsCreativeTab.isBanner(name()))
            ticker.pneumatics$setBanner(name());
    }
}
