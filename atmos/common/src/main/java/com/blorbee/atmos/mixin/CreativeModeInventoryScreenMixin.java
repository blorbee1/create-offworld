package com.blorbee.atmos.mixin;

import com.blorbee.atmos.client.SectionBanner;
import com.blorbee.atmos.registry.AtmosCreativeTab;
import com.blorbee.atmos.registry.AtmosCreativeTab.Section;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin implements SectionBanner.Screen {
    @Unique
    private ResourceLocation atmos$hovered;

    @Override
    public boolean atmos$isHovered(ResourceLocation sprite) {
        return sprite.equals(atmos$hovered);
    }

    @Shadow
    private static CreativeModeTab selectedTab;
    @Shadow
    private float scrollOffs;

    @Unique
    private Map<Integer, Section> atmos$banners = Map.of();

    @Inject(
        method = {"selectTab", "refreshCurrentTabContents"},
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$ItemPickerMenu;scrollTo(F)V")
    )
    private void atmos$layout(CallbackInfo ci) {
        var menu = ((CreativeModeInventoryScreen) (Object) this).getMenu();
        atmos$banners = AtmosCreativeTab.layout(selectedTab, menu.items);
    }

    @Inject(method = "renderLabels", at = @At("TAIL"))
    private void atmos$renderBanners(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        atmos$hovered = null;
        if (atmos$banners.isEmpty())
            return;

        var screen = (CreativeModeInventoryScreen) (Object) this;
        var menu = screen.getMenu();
        int left = screen.getGuiLeft() + 8;
        int firstRow = Math.round(scrollOffs * Math.max(0, (menu.items.size() + 8) / 9 - 5));

        for (var entry : atmos$banners.entrySet()) {
            int row = entry.getKey() - firstRow;
            if (row < 0 || row >= 5)
                continue;

            int y = 17 + row * 18;
            Section section = entry.getValue();
            int top = screen.getGuiTop() + y;
            if (mouseX >= left && mouseX < left + 162 && mouseY >= top && mouseY < top + 18)
                atmos$hovered = section.sprite();

            SectionBanner.render(graphics, section, 8, y);
        }
    }
}
