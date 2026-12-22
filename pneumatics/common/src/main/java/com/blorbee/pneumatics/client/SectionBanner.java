package com.blorbee.pneumatics.client;

import com.blorbee.pneumatics.registry.PneumaticsCreativeTab.Section;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

// Adapted from SimulatedCreativeTab in Simulated (MIT, see Simulated-LICENSE.txt).
public final class SectionBanner {
    public interface Screen {
        boolean pneumatics$isHovered(ResourceLocation sprite);
    }

    public interface Ticker {
        void pneumatics$setBanner(ResourceLocation sprite);
    }

    public static void render(GuiGraphics graphics, Section section, int x, int y) {
        Font font = Minecraft.getInstance().font;
        graphics.blitSprite(section.sprite(), x, y, 162, 18);
        Component text = section.title();
        int textWidth = font.width(text);
        graphics.fill(x + 2, y + 2, x + textWidth + 8, y + 16, section.background());
        drawAuraText(graphics, text, section.secondaryColor(), section.primaryColor(), x + 5, y + 5);
    }

    private static void drawAuraText(GuiGraphics graphics, Component text, int color1, int color2, int x, int y) {
        Font font = Minecraft.getInstance().font;
        Window window = Minecraft.getInstance().getWindow();
        float scale = (float)window.getGuiScale();
        graphics.drawString(font, text, x, y, color1, true);
        PoseStack ps = graphics.pose();
        ps.pushPose();
        ps.translate(0.0F, 0.0F, 1.0F);
        Matrix4f pose = ps.last().copy().pose();
        Vector3f position = pose.transformPosition(new Vector3f(x, y, 0.0F));
        Vector3f corner = pose.transformPosition(new Vector3f(x + font.width(text), y + 9.0F / 1.8F, 0.0F));
        position.mul(scale);
        corner.mul(scale);
        int height = (int)(corner.y - position.y);
        int width = (int)(corner.x - position.x);
        RenderSystem.enableScissor((int)position.x, window.getHeight() - (int)position.y - height, width, height);
        graphics.drawString(font, text, x, y, color2, false);
        RenderSystem.disableScissor();
        ps.popPose();
    }
}
