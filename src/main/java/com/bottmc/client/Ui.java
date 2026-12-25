package com.bottmc.client;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

// smooth font and line icons, so the menu does not look like vanilla Minecraft
public final class Ui {
    private static final FontDescription FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("bottclient", "ui"));

    public static Component t(String s) { return Component.literal(s).withStyle(st -> st.withFont(FONT)); }

    public static void icon(GuiGraphicsExtractor g, String name, int x, int y, int size) {
        g.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("bottclient", "textures/ui/" + name + ".png"), x, y, 0, 0, size, size, size, size);
    }

    public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        int r = Math.min(6, Math.min(w, h) / 2);
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            int cut = r - (int) Math.round(Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
            g.fill(x + cut, y + i, x + w - cut, y + i + 1, color);
            g.fill(x + cut, y + h - i - 1, x + w - cut, y + h - i, color);
        }
    }
}
