package com.bottmc.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;

// the payment celebration: flash, light rays, shockwaves, fireworks, spinning coins and a shaking total
public final class Fx {
    private static long played;

    private static int rainbow(float hue, int alpha) { return alpha << 24 | (java.awt.Color.HSBtoRGB(hue, 0.85f, 1f) & 0xFFFFFF); }

    public static void draw(GuiGraphicsExtractor g) {
        long age = System.currentTimeMillis() - Bott.fxStart;
        if (!Bott.fx || age > 6000) return;
        Minecraft c = Minecraft.getInstance();
        if (played != Bott.fxStart) {
            played = Bott.fxStart;
            var sound = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.PLAYER_LEVELUP);
            c.getSoundManager().play(SimpleSoundInstance.forUI(sound, 0.9f, 1f));
        }
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 3;
        float fade = Math.min(1f, (6000 - age) / 1000f);
        if (age < 400) g.fill(0, 0, w, h, (int) (200 * (1 - age / 400f)) << 24 | 0xFFE680);
        for (int ray = 0; ray < 16; ray++) {
            double a = ray * Math.PI / 8 + age / 900.0;
            for (int d = 30; d < w / 2; d += 8) {
                int x = cx + (int) (Math.cos(a) * d), y = cy + (int) (Math.sin(a) * d), s = 2 + d / 30;
                g.fill(x - s / 2, y - s / 2, x + s / 2, y + s / 2, rainbow(ray / 16f, (int) (70 * fade)));
            }
        }
        for (int ring = 0; ring < 3; ring++) {
            long p = (age + ring * 300) % 900;
            for (int i = 0; i < 72; i++) {
                int x = cx + (int) (Math.cos(i * Math.PI / 36) * p / 3), y = cy + (int) (Math.sin(i * Math.PI / 36) * p / 3);
                g.fill(x - 1, y - 1, x + 2, y + 2, (int) ((900 - p) / 4 * fade) << 24 | 0xFFFFFF);
            }
        }
        for (int burst = 0; burst < 10; burst++) {
            long p = age - burst * 450;
            if (p < 0 || p > 1100) continue;
            int bx = 40 + burst * 137 % Math.max(1, w - 80), by = 30 + burst * 91 % Math.max(1, h / 2);
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20, reach = (30 + i % 3 * 22) * Math.sin(p / 1100.0 * Math.PI / 2);
                int x = bx + (int) (Math.cos(a) * reach), y = by + (int) (Math.sin(a) * reach + p * p / 26000.0);
                g.fill(x, y, x + 3, y + 3, rainbow(burst * 0.17f + i % 3 * 0.05f, (int) (255 * (1 - p / 1100.0))));
            }
        }
        for (int i = 0; i < 70; i++) {
            int x = i * 97 % w, y = (int) ((age * (80 + i % 6 * 30) / 1000 + i * 61) % (h + 20)) - 10;
            int half = 1 + (int) (Math.abs(Math.sin(age / 120.0 + i)) * 4);
            g.fill(x - half, y - 4, x + half, y + 4, (int) (255 * fade) << 24 | 0xC88A00);
            g.fill(x - Math.max(1, half - 1), y - 3, x + Math.max(1, half - 1), y + 3, (int) (255 * fade) << 24 | 0xFFD830);
        }
        String big = "+" + Bott.money(Bott.fxAmount);
        float pop = age < 300 ? age / 300f * 6 : 5 + (float) Math.sin(age / 110.0) * 0.4f;
        int shake = age < 1500 ? (int) (Math.sin(age / 18.0) * 4) : 0;
        g.pose().pushMatrix();
        g.pose().translate(cx + shake, cy - 12);
        g.pose().scale(pop, pop);
        g.centeredText(c.font, big, 0, 0, rainbow(age / 900f % 1, 255));
        g.pose().popMatrix();
        g.pose().pushMatrix();
        g.pose().translate(cx, cy + 36);
        g.pose().scale(2, 2);
        g.centeredText(c.font, (Bott.fxAmount >= 100_000_000L ? "JACKPOT from " : "PAID by ") + Bott.fxName, 0, 0, 0xFFFFFFFF);
        g.pose().popMatrix();
    }
}
