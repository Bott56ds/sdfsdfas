package com.bottmc.client;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.nio.file.*;
import java.util.Locale;

// dark HUD color, picked from a hue wheel or typed as a hex code
public class Dark extends Screen {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bottdark.txt");
    public static int tint = 0x2FE6D0;
    static {
        try { tint = Integer.parseInt(Files.readString(FILE).trim(), 16); } catch (Exception ignored) {}
    }
    private EditBox hex;
    public Dark() { super(Component.literal("Dark mode color")); }

    public static boolean on() { return Mods.on("Dark mode"); }
    public static int text() { return 0xFF000000 | tint; }
    public static int back() {
        return 0xE0000000 | ((tint >> 16 & 255) / 9) << 16 | ((tint >> 8 & 255) / 9) << 8 | (tint & 255) / 9;
    }

    @Override protected void init() {
        hex = addRenderableWidget(new EditBox(font, width / 2 - 50, height / 2 + 62, 100, 18, Component.literal("Hex")));
        hex.setMaxLength(7);
        hex.setValue(String.format(Locale.ROOT, "#%06X", tint));
        hex.setResponder(s -> {
            String t = s.startsWith("#") ? s.substring(1) : s;
            if (t.matches("[0-9a-fA-F]{6}")) tint = Integer.parseInt(t, 16);
        });
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> minecraft.gui.setScreen(new Hub())).bounds(width / 2 - 50, height / 2 + 86, 100, 20).build());
    }

    private static int wheel(double dx, double dy) {
        double hue = (Math.atan2(dy, dx) / (Math.PI * 2) + 1) % 1;
        return java.awt.Color.HSBtoRGB((float) hue, (float) Math.min(1, Math.hypot(dx, dy) / 56), 1f) & 0xFFFFFF;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX_, int mouseY_, float delta_) {
        int cx = width / 2, cy = height / 2;
        g.fill(cx - 80, cy - 82, cx + 80, cy + 112, 0xF017181D);
        for (int dx = -56; dx < 56; dx += 2)
            for (int dy = -56; dy < 56; dy += 2)
                if (dx * dx + dy * dy <= 56 * 56) g.fill(cx + dx, cy + dy - 4, cx + dx + 2, cy + dy - 2, 0xFF000000 | wheel(dx, dy));
        g.centeredText(font, "Pick a color or type a hex code", cx, cy - 76, text());
        g.fill(cx + 58, cy + 62, cx + 74, cy + 80, text());
        super.extractRenderState(g, mouseX_, mouseY_, delta_);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        double dx = e.x() - width / 2, dy = e.y() - (height / 2 - 4);
        if (Math.hypot(dx, dy) <= 56) {
            hex.setValue(String.format(Locale.ROOT, "#%06X", wheel(dx, dy)));
            return true;
        }
        return super.mouseClicked(e, doubled);
    }
    @Override public void removed() {
        try { Files.writeString(FILE, Integer.toHexString(tint)); } catch (Exception ignored) {}
    }
    @Override public boolean isPauseScreen() { return false; }
}
