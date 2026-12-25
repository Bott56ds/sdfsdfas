package com.bottmc.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

// the face and hat layer of your own skin
public final class Face {
    public static void draw(GuiGraphicsExtractor g, int x, int y, int size) {
        Minecraft c = Minecraft.getInstance();
        if (c.player == null) return;
        var skin = c.player.getSkin().body().texturePath();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 8f, size / 8f);
        g.blit(RenderPipelines.GUI_TEXTURED, skin, 0, 0, 8, 8, 8, 8, 64, 64);
        g.blit(RenderPipelines.GUI_TEXTURED, skin, 0, 0, 40, 8, 8, 8, 64, 64);
        g.pose().popMatrix();
    }
}
