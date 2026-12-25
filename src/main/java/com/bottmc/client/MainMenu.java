package com.bottmc.client;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import java.util.*;

public class MainMenu extends Screen {
    private static boolean vanilla;
    private final List<Button> cards = new ArrayList<>();
    public MainMenu() { super(Component.literal("BOTT CLIENT")); }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            ScreenEvents.afterExtract(screen).register((s, g, mouseX0, mouseY0, delta0) -> {
                String mark = "\uD83E\uDD16 BOTT CLIENT";
                g.text(client.font, mark, s.width - client.font.width(mark) - 4, s.height - 11, Hub.accent);
            });
            if (!(screen instanceof TitleScreen)) return;
            if (!vanilla) client.execute(() -> client.gui.setScreen(new MainMenu()));
            else net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen).add(
                    Button.builder(Component.literal("BOTT Menu"), b -> { vanilla = false; client.gui.setScreen(new MainMenu()); })
                            .bounds(6, 6, 80, 20).build());
        });
    }

    private void card(String label, int x, int y, int w, Runnable run) {
        Button b = addRenderableWidget(Button.builder(Component.literal(label), p -> run.run()).bounds(x, y, w, 20).build());
        b.setAlpha(0f);
        cards.add(b);
    }

    @Override protected void init() {
        cards.clear();
        int x = width / 2 - 100, y = height / 2 - 20;
        card("SINGLEPLAYER", x, y, 200, () -> minecraft.gui.setScreen(new SelectWorldScreen(this)));
        card("MULTIPLAYER", x, y + 24, 200, () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this)));
        card("OPTIONS", x, y + 48, 98, this::options);
        card("MODS", x + 102, y + 48, 98, () -> minecraft.gui.setScreen(new Hub()));
        card("VANILLA MENU", x, y + 72, 98, () -> { vanilla = true; minecraft.gui.setScreen(new TitleScreen()); });
        card("QUIT", x + 102, y + 72, 98, () -> minecraft.stop());
    }

    // the constructor differs between versions, so fill it by parameter type
    private void options() {
        try {
            for (var c : Class.forName("net.minecraft.client.gui.screens.options.OptionsScreen").getConstructors()) {
                Object[] args = Arrays.stream(c.getParameterTypes()).map(t -> t == boolean.class ? (Object) false : t == Screen.class ? this : minecraft.options).toArray();
                minecraft.gui.setScreen((Screen) c.newInstance(args));
                return;
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX_, int mouseY_, float delta_) {
        g.fill(0, 0, width, height, 0x90080A12);
        winter(g);
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f - 70);
        g.pose().scale(3, 3);
        g.centeredText(font, "BOTT CLIENT", 0, 0, 0xFFFFFFFF);
        g.pose().popMatrix();
        g.fill(width / 2 - 30, height / 2 - 40, width / 2 + 30, height / 2 - 38, Hub.accent);
        super.extractRenderState(g, mouseX_, mouseY_, delta_);
        for (Button b : cards) {
            round(g, b.getX(), b.getY(), b.getWidth(), 20, b.isHovered() ? Hub.accent : 0xC0181A22);
            g.centeredText(font, b.getMessage().getString(), b.getX() + b.getWidth() / 2, b.getY() + 6, 0xFFFFFFFF);
        }
        g.text(font, "Welcome, " + minecraft.getUser().getName(), 6, height - 30, 0xFFFFFFFF);
    }
    private static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        int r = h / 2;
        for (int row = 0; row < h; row++) {
            double d = r - row - 0.5;
            int cut = r - (int) Math.round(Math.sqrt(r * r - d * d));
            g.fill(x + cut, y + row, x + w - cut, y + row + 1, color);
        }
    }

    // holiday decorations: snowfall, snow drifts, a string of lights and a greeting
    private void winter(GuiGraphicsExtractor g) {
        long t = System.currentTimeMillis();
        for (int i = 0; i < 140; i++) {
            int size = 1 + i % 3 / 2;
            int y = (int) ((t / (18 + i % 6 * 6) + i * 53) % (height + 10)) - 5;
            int x = Math.floorMod(i * 97 + (int) (Math.sin(t / 900.0 + i) * 8), width);
            g.fill(x, y, x + size, y + size, i % 3 == 0 ? 0xFFFFFFFF : 0xA0DDEEFF);
        }
        for (int x = 0; x < width; x += 2) {
            int drift = 12 + (int) (Math.sin(x / 37.0) * 5 + Math.sin(x / 13.0) * 2);
            g.fill(x, height - drift, x + 2, height, 0xE0EAF4FF);
        }
        int[] bulbs = {0xFFFF4040, 0xFF40E060, 0xFFFFD040, 0xFF40A0FF};
        for (int x = 0, n = 0; x < width; x += 14, n++) {
            int sag = (int) (Math.abs(Math.sin(x / 45.0)) * 7);
            g.fill(x, 3 + sag, x + 14, 4 + sag, 0xFF1F5C32);
            boolean lit = (t / 500 + n) % 3 != 0;
            g.fill(x + 5, 4 + sag, x + 9, 9 + sag, lit ? bulbs[n % 4] : 0xFF555560);
        }
        g.centeredText(font, "\u2744 Happy Holidays \u2744", width / 2, height / 2 - 34, 0xFFDDF2FF);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
}
