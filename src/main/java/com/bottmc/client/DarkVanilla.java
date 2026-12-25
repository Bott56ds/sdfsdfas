package com.bottmc.client;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

// dark mode for the vanilla hotbar and inventory panels
public final class DarkVanilla {
    private static int shade(int alpha) { return (alpha << 24) | (Dark.back() & 0xFFFFFF); }

    private static void slot(GuiGraphicsExtractor g, Minecraft c, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        g.item(stack, x, y);
        g.itemDecorations(c.font, stack, x, y);
    }

    private static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color); g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color); g.fill(x + w - 1, y, x + w, y + h, color);
    }

    // container position and size are not public
    private static int field(Object screen, String name) throws Exception {
        var f = AbstractContainerScreen.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.getInt(screen);
    }

    public static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, vanilla -> Huds.wrap(vanilla, (g, original) -> {
            original.accept(g);
            Minecraft c = Minecraft.getInstance();
            if (!(Dark.on() || Hub.hotbarOn) || c.player == null || c.player.isSpectator()) return;
            var inv = c.player.getInventory();
            int x = g.guiWidth() / 2 - 91, y = g.guiHeight() - 22;
            if (Hub.hotbarOn) Hub.paint(g, x, y, 182, 22, Hub.game);
            else g.fill(x, y, x + 182, y + 22, shade(0xC8));
            frame(g, x, y, 182, 22, Dark.text());
            frame(g, x + inv.getSelectedSlot() * 20, y - 1, 22, 24, 0xFFFFFFFF);
            for (int i = 0; i < 9; i++) slot(g, c, inv.getItem(i), x + 3 + i * 20, y + 3);
            ItemStack off = c.player.getOffhandItem();
            if (!off.isEmpty()) {
                g.fill(x - 29, y, x - 7, y + 22, shade(0xC8));
                frame(g, x - 29, y, 22, 22, Dark.text());
                slot(g, c, off, x - 26, y + 3);
            }
        }));
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof net.minecraft.client.gui.screens.PauseScreen)
                ScreenEvents.afterExtract(screen).register((s, g, mouseX0, mouseY0, delta0) -> {
                    if (!Hub.menuOn) return;
                    for (var wd : net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(s)) {
                        if (!(wd instanceof net.minecraft.client.gui.components.AbstractButton)) continue;
                        int bx = wd.getX(), by = wd.getY(), bw = wd.getWidth(), bh = wd.getHeight();
                        int edge = wd.isHovered() ? 0xFFFFFFFF : Hub.accent;
                        if (bw >= 60) { // text buttons are repainted; small icon buttons only get a rim
                            Hub.paint(g, bx, by, bw, bh, Hub.theme);
                            g.centeredText(client.font, wd.getMessage(), bx + bw / 2, by + (bh - 8) / 2, 0xFFFFFFFF);
                        }
                        frame(g, bx, by, bw, bh, edge);
                    }
                });
            if (!(screen instanceof AbstractContainerScreen<?>)) return;
            // after the panel texture, before the items, so items stay bright
            ScreenEvents.afterBackground(screen).register((Screen s, GuiGraphicsExtractor g, int mouseX0, int mouseY0, float delta0) -> {
                if (!(Dark.on() || Hub.invOn)) return;
                try {
                    int x = field(s, "leftPos"), y = field(s, "topPos"), pw = field(s, "imageWidth"), ph = field(s, "imageHeight");
                    int px = x + 2, py = y + 2, w2 = pw - 4, h2 = ph - 4;
                    // leave the window that shows your player uncovered
                    int hx = 0, hy = 0, hw = 0, hh = 0;
                    if (s instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen) { hx = x + 26; hy = y + 8; hw = 50; hh = 70; }
                    else if (s instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) { hx = x + 73; hy = y + 6; hw = 33; hh = 44; }
                    int[][] parts = hw == 0 ? new int[][]{{px, py, w2, h2}} : new int[][]{{px, py, w2, hy - py}, {px, hy + hh, w2, py + h2 - hy - hh},
                            {px, hy, hx - px, hh}, {hx + hw, hy, px + w2 - hx - hw, hh}};
                    for (int[] r : parts) {
                        if (Hub.invOn) Hub.part(g, px, py, w2, h2, Hub.game, r[0], r[1], r[2], r[3]);
                        else g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], shade(0xB8));
                    }
                    frame(g, x, y, pw, ph, Dark.text());
                } catch (Exception e) { e.printStackTrace(); }
            });
        });
    }
}
