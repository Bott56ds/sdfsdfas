package com.bottmc.client;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;

public class Mods {
    public static final class Mod {
        public final String name, cat; final Function<Minecraft, String> text;
        public boolean on, bg = true, border, held; public int alpha = 60, key = -1, ox, oy;
        public final int[] home = new int[2]; public int x, y, scale = 100, color, width = 40, height = 13;
        Mod(String name, String cat, Function<Minecraft, String> text) { this.name = name; this.cat = cat; this.text = text; }
    }
    public static final List<Mod> ALL = new ArrayList<>();
    public static final int[] COLORS = {0xFF2FE6D0, 0xFF3CFF8F, 0xFFFFFFFF, 0xFFFF5050, 0xFFFFD830, 0xFFFF66CC};
    public static String profile = "pvp";
    public static int layout = 1;
    private static final Deque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean wasL, wasR, sprintSet, sneakSet;
    private static double px, pz, speed;

    private static net.minecraft.client.KeyMapping zoomKey;
    private static int oldFov;
    private static boolean zoomed, nightSet, bobSet, oldBob, tiltSet;
    private static double oldTilt;
    private static long hitAt;
    private static final net.minecraft.world.entity.EquipmentSlot[] ARMOR = {net.minecraft.world.entity.EquipmentSlot.HEAD,
            net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};

    private static int count(Minecraft c, net.minecraft.world.item.Item item) {
        int n = 0;
        var inv = c.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }
    private static String armor(Minecraft c, boolean percent) {
        StringJoiner s = new StringJoiner(" | ");
        for (var slot : ARMOR) {
            var a = c.player.getItemBySlot(slot);
            if (!a.isDamageableItem()) continue;
            int left = a.getMaxDamage() - a.getDamageValue();
            s.add(percent ? slot.getName() + " " + left * 100 / a.getMaxDamage() + "%" : a.getHoverName().getString() + " " + left);
        }
        return s.length() == 0 ? "No armor" : s.toString();
    }

    // lowers heavy video settings and puts the old ones back when switched off, even after a restart
    private static void optimize(Minecraft c) {
        var file = FabricLoader.getInstance().getConfigDir().resolve("bottfps.txt");
        boolean want = on("FPS optimizer"), active = Files.exists(file);
        if (want == active) return;
        var o = c.options;
        try {
            if (want) {
                Files.writeString(file, o.renderDistance().get() + " " + o.simulationDistance().get() + " " + o.biomeBlendRadius().get() + " " + o.entityShadows().get() + " " + o.enableVsync().get());
                o.renderDistance().set(Math.min(8, o.renderDistance().get()));
                o.simulationDistance().set(5);
                o.biomeBlendRadius().set(0);
                o.entityShadows().set(false);
                o.enableVsync().set(false);
            } else {
                String[] p = Files.readString(file).trim().split(" ");
                o.renderDistance().set(Integer.parseInt(p[0]));
                o.simulationDistance().set(Integer.parseInt(p[1]));
                o.biomeBlendRadius().set(Integer.parseInt(p[2]));
                o.entityShadows().set(Boolean.parseBoolean(p[3]));
                o.enableVsync().set(Boolean.parseBoolean(p[4]));
                Files.delete(file);
            }
            o.save();
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static void effects(Minecraft c) {
        boolean zoom = on("Zoom") && zoomKey.isDown();
        if (zoom && !zoomed) { oldFov = c.options.fov().get(); c.options.fov().set(30); }
        if (!zoom && zoomed) c.options.fov().set(oldFov);
        zoomed = zoom;
        boolean night = on("Fullbright");
        if (night) c.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 400, 0, false, false));
        else if (nightSet) c.player.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
        nightSet = night;
        boolean bob = on("No view bobbing");
        if (bob && !bobSet) { oldBob = c.options.bobView().get(); c.options.bobView().set(false); }
        if (!bob && bobSet) c.options.bobView().set(oldBob);
        bobSet = bob;
        boolean tilt = on("No damage tilt");
        if (tilt && !tiltSet) { oldTilt = c.options.damageTiltStrength().get(); c.options.damageTiltStrength().set(0.0); }
        if (!tilt && tiltSet) c.options.damageTiltStrength().set(oldTilt);
        tiltSet = tilt;
        if (c.crosshairPickEntity instanceof net.minecraft.world.entity.LivingEntity t && t.hurtTime > 0 && c.options.keyAttack.isDown())
            hitAt = System.currentTimeMillis();
    }

    private static int cps(Deque<Long> q) {
        while (!q.isEmpty() && System.currentTimeMillis() - q.peek() > 1000) q.poll();
        return q.size();
    }
    private static String key(boolean down, String s) { return down ? "[" + s + "]" : " " + s + " "; }
    private static void add(String name, String cat, Function<Minecraft, String> text) {
        Mod m = new Mod(name, cat, text);
        m.x = 120 + (ALL.size() / 8) * 110; m.y = 6 + (ALL.size() % 8) * 16;
        m.home[0] = m.x; m.home[1] = m.y;
        ALL.add(m);
    }
    public static void reset(Mod m) {
        m.on = false; m.bg = true; m.border = false; m.alpha = 60; m.key = -1; m.ox = m.oy = 0; m.scale = 100; m.color = 0; m.x = m.home[0]; m.y = m.home[1];
    }
    private static boolean shadowSet, oldShadow;
    // hand position offsets, used by the HeldState mixin
    public static Mod position(net.minecraft.world.item.Item i) {
        String n = i == net.minecraft.world.item.Items.SHIELD ? "Shield position" : i == net.minecraft.world.item.Items.END_CRYSTAL ? "Crystal position"
                : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).getPath().endsWith("_sword") ? "Sword position" : null;
        for (Mod m : ALL) if (m.on && m.name.equals(n)) return m;
        return null;
    }
    public static boolean on(String name) { for (Mod m : ALL) if (m.name.equals(name)) return m.on; return false; }

    // looked up at runtime because the signature changed between game versions
    private static boolean keyHeld(Minecraft c, int key) {
        try {
            for (var m : com.mojang.blaze3d.platform.InputConstants.class.getMethods())
                if (m.getName().equals("isKeyDown")) return (boolean) (m.getParameterCount() == 1 ? m.invoke(null, key) : m.invoke(null, c.getWindow(), key));
        } catch (Exception ignored) {}
        return false;
    }

    public static void init() {
        DarkVanilla.register();
        AntiLeak.register();
        add("CPS", "Combat", c -> "LMB " + cps(left) + " CPS | RMB " + cps(right) + " CPS");
        add("Keystrokes", "Combat", c -> key(c.options.keyUp.isDown(), "W") + key(c.options.keyLeft.isDown(), "A") + key(c.options.keyDown.isDown(), "S")
                + key(c.options.keyRight.isDown(), "D") + key(c.options.keyJump.isDown(), "Space") + key(c.options.keyShift.isDown(), "Shift") + key(c.options.keySprint.isDown(), "Sprint"));
        add("Clock", "HUD", c -> java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")));
        add("Direction", "HUD", c -> "Facing " + c.player.getDirection().getName());
        add("Biome", "HUD", c -> c.level.getBiome(c.player.blockPosition()).getRegisteredName().replace("minecraft:", ""));
        add("Speed", "HUD", c -> String.format(Locale.ROOT, "%.1f blocks/s", speed));
        add("Experience", "HUD", c -> "Level " + c.player.experienceLevel);
        add("Server info", "Miscellaneous", c -> c.getCurrentServer() == null ? "Singleplayer" : c.getCurrentServer().ip);
        add("Potion effects", "Player", c -> {
            StringJoiner s = new StringJoiner(", ");
            for (var e : c.player.getActiveEffects()) s.add(e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1) + " (" + e.getDuration() / 20 + "s)");
            return s.length() == 0 ? "No effects" : s.toString();
        });
        add("Toggle sprint", "Player", null);
        add("Toggle sneak", "Player", null);
        add("FPS", "HUD", c -> c.getFps() + " FPS");
        add("Ping", "HUD", c -> {
            var info = c.player.connection.getPlayerInfo(c.player.getUUID());
            return Ping.get() + " ms";
        });
        add("Coordinates", "HUD", c -> "XYZ " + c.player.getBlockX() + " " + c.player.getBlockY() + " " + c.player.getBlockZ());
        add("Armor durability", "Combat", c -> armor(c, false));
        add("Armor status", "Combat", c -> armor(c, true));
        add("Item counter", "Combat", c -> c.player.getMainHandItem().isEmpty() ? "Empty hand"
                : c.player.getMainHandItem().getHoverName().getString() + " x" + count(c, c.player.getMainHandItem().getItem()));
        add("Totem counter", "Combat", c -> "Totems " + count(c, net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
        add("Crystal counter", "Combat", c -> "Crystals " + count(c, net.minecraft.world.item.Items.END_CRYSTAL));
        add("Target info", "Combat", c -> c.crosshairPickEntity == null ? "No target"
                : c.crosshairPickEntity.getName().getString() + String.format(Locale.ROOT, " %.1f blocks", c.player.distanceTo(c.crosshairPickEntity)));
        add("Hit indicator", "Combat", null);
        add("Zoom", "Render", null);
        add("Fullbright", "Render", null);
        add("No view bobbing", "Render", null);
        add("No damage tilt", "Render", null);
        zoomKey = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(new net.minecraft.client.KeyMapping(
                "key.bottclient.zoom", com.mojang.blaze3d.platform.InputConstants.KEY_C,
                net.minecraft.client.KeyMapping.Category.MISC));
        add("Sword position", "Render", null);
        add("Crystal position", "Render", null);
        add("Shield position", "Render", null);
        add("No pumpkin overlay", "Render", null);
        add("No entity shadows", "Performance", null);
        HudElementRegistry.replaceElement(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.MISC_OVERLAYS,
                vanilla -> Huds.wrap(vanilla, (g, original) -> { if (!on("No pumpkin overlay")) original.accept(g); }));
        add("Low fire", "Combat", null);
        add("Dark mode", "Miscellaneous", null);
        add("OG Donut scoreboard", "Miscellaneous", null);
        add("FPS optimizer", "Performance", null);
        add("Chat timestamps", "Miscellaneous", null);
        add("Armor warnings", "Combat", c -> {
            for (var slot : ARMOR) {
                var a = c.player.getItemBySlot(slot);
                if (a.isDamageableItem() && (a.getMaxDamage() - a.getDamageValue()) * 5 < a.getMaxDamage()) return "LOW ARMOR: " + a.getHoverName().getString();
            }
            return "Armor OK";
        });
        add("Inventory HUD", "HUD", null);
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.MODIFY_GAME.register((msg, overlay) -> overlay || !on("Chat timestamps") ? msg
                : net.minecraft.network.chat.Component.literal("[" + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) + "] ").append(msg));
        load();
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            if (c.player == null) return;
            for (Mod m : ALL) {
                boolean down = m.key >= 0 && c.mouseHandler.isMouseGrabbed() && keyHeld(c, m.key);
                if (down && !m.held) { m.on = !m.on; save(); }
                m.held = down;
            }
            boolean shadow = on("No entity shadows");
            if (shadow && !shadowSet) { oldShadow = c.options.entityShadows().get(); c.options.entityShadows().set(false); }
            if (!shadow && shadowSet) c.options.entityShadows().set(oldShadow);
            shadowSet = shadow;
            optimize(c);
            effects(c);
            speed = Math.min(100, Math.hypot(c.player.getX() - px, c.player.getZ() - pz) * 20);
            px = c.player.getX(); pz = c.player.getZ();
            boolean sprint = on("Toggle sprint"), sneak = on("Toggle sneak");
            if (sprint) c.options.keySprint.setDown(true); else if (sprintSet) c.options.keySprint.setDown(false);
            if (sneak) c.options.keyShift.setDown(true); else if (sneakSet) c.options.keyShift.setDown(false);
            sprintSet = sprint; sneakSet = sneak;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("bottclient", "mods"), (g, delta) -> {
            Minecraft c = Minecraft.getInstance();
            if (c.player == null || c.level == null) return;
            // sampled every frame for a rolling 1-second count
            boolean l = c.options.keyAttack.isDown(), r = c.options.keyUse.isDown();
            if (l && !wasL) left.add(System.currentTimeMillis());
            if (r && !wasR) right.add(System.currentTimeMillis());
            wasL = l; wasR = r;
            draw(g, c);
            if (on("Hit indicator") && System.currentTimeMillis() - hitAt < 250) {
                int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
                for (int i = 4; i < 8; i++)
                    for (int dx : new int[]{-i, i}) for (int dy : new int[]{-i, i}) g.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, 0xFFFF5050);
            }
        });
    }

    private static void cell(GuiGraphicsExtractor g, Minecraft c, int x, int y, int w, int h, boolean down, int color, String... lines) {
        g.fill(x, y, x + w, y + h, down ? 0xF0FFFFFF : Dark.on() ? Dark.back() : 0x70101014);
        g.fill(x, y, x + w, y + 1, color); g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color); g.fill(x + w - 1, y, x + w, y + h, color);
        for (int i = 0; i < lines.length; i++)
            g.centeredText(c.font, lines[i], x + w / 2, y + h / 2 - lines.length * 5 + i * 10 + 1, down ? 0xFF808080 : 0xFFFFFFFF);
    }
    private static void keys(GuiGraphicsExtractor g, Minecraft c, Mod m) {
        m.width = 76; m.height = 94;
        int col = Dark.on() ? Dark.text() : m.color == 0 ? 0xFFF5E02A : COLORS[m.color];
        var o = c.options;
        cell(g, c, 26, 0, 24, 24, o.keyUp.isDown(), col, "W");
        cell(g, c, 0, 26, 24, 24, o.keyLeft.isDown(), col, "A");
        cell(g, c, 26, 26, 24, 24, o.keyDown.isDown(), col, "S");
        cell(g, c, 52, 26, 24, 24, o.keyRight.isDown(), col, "D");
        cell(g, c, 0, 52, 76, 9, o.keyJump.isDown(), col);
        cell(g, c, 0, 63, 38, 31, o.keyAttack.isDown(), col, "LMB", cps(left) + " CPS");
        cell(g, c, 38, 63, 38, 31, o.keyUse.isDown(), col, "RMB", cps(right) + " CPS");
    }
    private static void armorBoxes(GuiGraphicsExtractor g, Minecraft c, Mod m) {
        m.width = 90; m.height = 24;
        g.fill(0, 0, 90, 24, Dark.on() ? Dark.back() : 0xFF202022);
        for (int i = 0; i < 4; i++) {
            int x = 2 + i * 22;
            g.fill(x, 2, x + 20, 22, Dark.on() ? Dark.text() : 0xFF8B8B8B);
            g.fill(x + 1, 3, x + 19, 21, Dark.on() ? Dark.back() : 0xFF5A5A5A);
            var a = c.player.getItemBySlot(ARMOR[i]);
            if (a.isEmpty()) continue;
            g.item(a, x + 2, 3);
            if (!a.isDamageableItem() || a.getDamageValue() == 0) continue;
            float f = 1 - a.getDamageValue() / (float) a.getMaxDamage();
            g.fill(x + 3, 18, x + 17, 20, 0xFF000000);
            g.fill(x + 3, 18, x + 3 + Math.round(14 * f), 19, f > 0.5f ? 0xFF40E040 : f > 0.2f ? 0xFFE0E030 : 0xFFE04030);
        }
    }
    private static String iconFor;
    private static int[] icon;
    private static void server(GuiGraphicsExtractor g, Minecraft c, Mod m) {
        var data = c.getCurrentServer();
        String ip = data == null ? "Singleplayer" : data.ip;
        byte[] bytes = data == null ? null : data.getIconBytes();
        if (bytes != null && !ip.equals(iconFor)) {
            iconFor = ip;
            icon = null;
            try {
                var img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                icon = new int[256];
                for (int i = 0; i < 256; i++) icon[i] = img.getRGB(i % 16 * img.getWidth() / 16, i / 16 * img.getHeight() / 16);
            } catch (Exception e) { e.printStackTrace(); }
        }
        boolean show = bytes != null && icon != null;
        int off = show ? 20 : 3;
        m.width = off + c.font.width(ip) + 3; m.height = 18;
        if (m.bg) g.fill(0, 0, m.width, 18, back(m));
        if (show) for (int i = 0; i < 256; i++) g.fill(1 + i % 16, 1 + i / 16, 2 + i % 16, 2 + i / 16, icon[i]);
        g.text(c.font, ip, off, 5, color(m));
    }

    private static int color(Mod m) { return Dark.on() ? Dark.text() : COLORS[m.color]; }
    private static int back(Mod m) { return Dark.on() ? Dark.back() : (m.alpha * 255 / 100) << 24 | 0x101014; }

    public static void draw(GuiGraphicsExtractor g, Minecraft c) {
        if (on("Inventory HUD")) for (int i = 9; i < 36; i++) {
            int x = 4 + (i % 9) * 18, y = g.guiHeight() - 110 + (i / 9 - 1) * 18;
            g.fill(x, y, x + 17, y + 17, 0x80101014);
            g.item(c.player.getInventory().getItem(i), x, y);
        }
        for (Mod m : ALL) {
            if (!m.on || m.text == null) continue;
            if (m.name.equals("Keystrokes") || m.name.equals("Armor status") || m.name.equals("Server info")) {
                g.pose().pushMatrix();
                g.pose().translate(m.x, m.y);
                g.pose().scale(m.scale / 100f, m.scale / 100f);
                if (m.name.equals("Keystrokes")) keys(g, c, m);
                else if (m.name.equals("Armor status")) armorBoxes(g, c, m);
                else server(g, c, m);
                g.pose().popMatrix();
                continue;
            }
            String s = m.text.apply(c);
            m.width = c.font.width(s) + 6;
            g.pose().pushMatrix();
            g.pose().translate(m.x, m.y);
            g.pose().scale(m.scale / 100f, m.scale / 100f);
            if (m.bg) g.fill(0, 0, m.width, 13, back(m));
            if (m.border) {
                int b = color(m);
                g.fill(0, 0, m.width, 1, b); g.fill(0, 12, m.width, 13, b); g.fill(0, 0, 1, 13, b); g.fill(m.width - 1, 0, m.width, 13, b);
            }
            g.text(c.font, s, 3, 3, color(m));
            g.pose().popMatrix();
        }
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("bottmods-" + profile + "-" + layout + ".txt"); }
    public static void save() {
        List<String> out = new ArrayList<>();
        for (Mod m : ALL) out.add(m.name + ";" + m.on + ";" + m.bg + ";" + m.x + ";" + m.y + ";" + m.scale + ";" + m.color + ";" + m.border + ";" + m.alpha + ";" + m.key + ";" + m.ox + ";" + m.oy);
        try { Files.write(file(), out); } catch (Exception ignored) {}
    }
    public static void load() {
        for (Mod m : ALL) reset(m);
        try {
            for (String line : Files.readAllLines(file())) {
                String[] p = line.split(";");
                for (Mod m : ALL) if (m.name.equals(p[0])) {
                    m.on = Boolean.parseBoolean(p[1]); m.bg = Boolean.parseBoolean(p[2]);
                    m.x = Integer.parseInt(p[3]); m.y = Integer.parseInt(p[4]); m.scale = Integer.parseInt(p[5]);
                    m.color = Math.floorMod(Integer.parseInt(p[6]), COLORS.length);
                    m.border = Boolean.parseBoolean(p[7]); m.alpha = Integer.parseInt(p[8]); m.key = Integer.parseInt(p[9]);
                    m.ox = Integer.parseInt(p[10]); m.oy = Integer.parseInt(p[11]);
                }
            }
        } catch (Exception ignored) {}
    }
}
