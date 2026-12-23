package com.blorbee.atmos.mixin;

import com.blorbee.atmos.client.SectionBanner;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Adapted from Simulated's SpriteContentsTickerMixin (MIT, see Simulated-LICENSE.txt).
@Mixin(targets = "net.minecraft.client.renderer.texture.SpriteContents$Ticker")
public abstract class SpriteContentsTickerMixin implements SectionBanner.Ticker {
    @Unique
    private ResourceLocation atmos$banner;

    @Override
    public void atmos$setBanner(ResourceLocation sprite) {
        atmos$banner = sprite;
    }

    @Inject(method = "tickAndUpload", at = @At("HEAD"), cancellable = true)
    private void atmos$pauseBanner(int x, int y, CallbackInfo ci) {
        if (atmos$banner != null && !(Minecraft.getInstance().screen instanceof SectionBanner.Screen screen
            && screen.atmos$isHovered(atmos$banner)))
            ci.cancel();
    }
}
