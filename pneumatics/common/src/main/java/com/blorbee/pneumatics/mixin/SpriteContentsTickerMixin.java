package com.blorbee.pneumatics.mixin;

import com.blorbee.pneumatics.client.SectionBanner;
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
    private ResourceLocation pneumatics$banner;

    @Override
    public void pneumatics$setBanner(ResourceLocation sprite) {
        pneumatics$banner = sprite;
    }

    @Inject(method = "tickAndUpload", at = @At("HEAD"), cancellable = true)
    private void pneumatics$pauseBanner(int x, int y, CallbackInfo ci) {
        if (pneumatics$banner != null && !(Minecraft.getInstance().screen instanceof SectionBanner.Screen screen
            && screen.pneumatics$isHovered(pneumatics$banner)))
            ci.cancel();
    }
}
