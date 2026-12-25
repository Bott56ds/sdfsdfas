package com.bottmc.client;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.*;

public class ModScreen extends Screen {
    private static final String[] CATS = {"All", "Combat", "HUD", "Render", "Player", "Performance", "Miscellaneous"};
    private int cat, page;
    private String query = "";
    private boolean editing;
    private Mods.Mod dragging, picked;
    private boolean binding;
    private long opened = System.currentTimeMillis();
    private final List<Mods.Mod> shown = new ArrayList<>();
    private final List<Button> rows = new ArrayList<>();
    public ModScreen() { super(Component.literal("BOTT modules")); }
    public ModScreen(boolean edit, Mods.Mod m) { this(); editing = edit; picked = m; }

    private Button button(String text, int x, int y, int w, Runnable run) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> run.run()).bounds(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        rows.clear();
        if (editing) { button("Done", width / 2 - 40, height - 28, 80, () -> { Mods.save(); minecraft.gui.setScreen(new Hub()); }); return; }
        int x = width / 2 - 155;
        if (picked != null) { settings(x); return; }
        button("Layout: " + Mods.layout, x, height - 50, 70, () -> { Mods.save(); Mods.layout = Mods.layout % 3 + 1; Mods.load(); rebuildWidgets(); });
        EditBox search = addRenderableWidget(new EditBox(font, x, 24, 150, 20, Component.literal("Search")));
        search.setValue(query);
        search.setResponder(s -> { query = s; page = 0; list(); });
        button("Category: " + CATS[cat], x + 155, 24, 155, () -> { cat = (cat + 1) % CATS.length; page = 0; rebuildWidgets(); });
        button("Edit HUD", x, height - 28, 100, () -> { editing = true; rebuildWidgets(); });
        button("Profile: " + (Mods.profile.equals("pvp") ? "PvP" : "Donut"), x + 105, height - 28, 100, () -> {
            Mods.save(); Mods.profile = Mods.profile.equals("pvp") ? "donut" : "pvp"; Mods.load(); rebuildWidgets();
        });
        button("Back", x + 210, height - 28, 100, () -> minecraft.gui.setScreen(new Menu()));
        list();
    }

    private void change(Runnable r) { r.run(); rebuildWidgets(); }

    private void settings(int x) {
        Mods.Mod m = picked;
        button(m.name + ": " + (m.on ? "ON" : "OFF"), x, 30, 310, () -> change(() -> m.on = !m.on));
        button(binding ? "Press a key (Esc clears)" : "Toggle key: " + (m.key < 0 ? "none" : com.mojang.blaze3d.platform.InputConstants.Type.KEYBOARD.getOrCreate(m.key).getDisplayName().getString()),
                x, 54, 310, () -> change(() -> binding = true));
        if (m.name.endsWith("position")) {
            button("Left", x, 78, 75, () -> change(() -> m.ox--));
            button("Right", x + 78, 78, 75, () -> change(() -> m.ox++));
            button("Down", x + 156, 78, 75, () -> change(() -> m.oy--));
            button("Up", x + 234, 78, 76, () -> change(() -> m.oy++));
        } else if (m.text != null) {
            button("Size: " + m.scale + "%", x, 78, 153, () -> change(() -> m.scale = m.scale >= 200 ? 50 : m.scale + 25));
            button("Next color", x + 157, 78, 153, () -> change(() -> m.color = (m.color + 1) % Mods.COLORS.length));
            button("Background: " + (m.bg ? "ON" : "OFF"), x, 102, 153, () -> change(() -> m.bg = !m.bg));
            button("Opacity: " + m.alpha + "%", x + 157, 102, 153, () -> change(() -> m.alpha = m.alpha >= 100 ? 20 : m.alpha + 20));
            button("Border: " + (m.border ? "ON" : "OFF"), x, 126, 310, () -> change(() -> m.border = !m.border));
        }
        if (m.name.equals("OG Donut scoreboard")) {
            String[] stat = {"Money", "Shards", "Kills", "Deaths", "Playtime", "Ping"};
            for (int i = 0; i < stat.length; i++) {
                int n = i;
                button(stat[i] + ": " + (Bott.stats[i] ? "ON" : "OFF"), x + (i % 2) * 157, 80 + (i / 2) * 24, 153,
                        () -> change(() -> { Bott.stats[n] = !Bott.stats[n]; Bott.save(); }));
            }
        }
        button("Reset module", x, height - 28, 153, () -> change(() -> Mods.reset(m)));
        button("Back", x + 157, height - 28, 153, () -> minecraft.gui.setScreen(new Hub()));
    }

    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        if (!binding) return super.keyPressed(e);
        picked.key = e.key() == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE ? -1 : e.key();
        binding = false;
        rebuildWidgets();
        return true;
    }

    private void list() {
        shown.clear();
        rows.forEach(this::removeWidget);
        rows.clear();
        int i = 0, per = Math.max(1, (height - 106) / 22) * 2;
        List<Mods.Mod> found = new ArrayList<>();
        for (Mods.Mod m : Mods.ALL) {
            if (cat != 0 && !m.cat.equals(CATS[cat]) || !m.name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) continue;
            found.add(m);
        }
        int pages = Math.max(1, (found.size() + per - 1) / per);
        page %= pages;
        for (Mods.Mod m : found.subList(Math.min(found.size(), page * per), Math.min(found.size(), (page + 1) * per))) {
            int x = width / 2 - 155 + (i % 2) * 155, y = 50 + (i / 2) * 22;
            shown.add(m);
            rows.add(button(m.name + ": " + (m.on ? "ON" : "OFF"), x, y, 150, () -> { m.on = !m.on; list(); }));
            i++;
        }
        if (pages > 1) rows.add(button("Page " + (page + 1) + " of " + pages, width / 2 - 75, height - 50, 150, () -> { page++; list(); }));
    }

    private Mods.Mod at(double x, double y) {
        for (Mods.Mod m : Mods.ALL)
            if (m.on && x >= m.x && y >= m.y && x <= m.x + m.width * m.scale / 100.0 && y <= m.y + m.height * m.scale / 100.0) return m;
        return null;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        if (!editing && picked == null && e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT)
            for (int i = 0; i < shown.size(); i++)
                if (rows.get(i).isMouseOver(e.x(), e.y())) { picked = shown.get(i); rebuildWidgets(); return true; }
        Mods.Mod m = editing ? at(e.x(), e.y()) : null;
        if (m == null) return super.mouseClicked(e, doubled);
        if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) dragging = m;
        else if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) m.color = (m.color + 1) % Mods.COLORS.length;
        else m.bg = !m.bg;
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(e, dx, dy);
        dragging.x = (int) Math.max(0, Math.min(width - 10, e.x() - 5));
        dragging.y = (int) Math.max(0, Math.min(height - 10, e.y() - 5));
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) { dragging = null; return super.mouseReleased(e); }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) {
        Mods.Mod m = editing ? at(x, y) : null;
        if (m == null) return super.mouseScrolled(x, y, h, v);
        m.scale = Math.max(50, Math.min(300, m.scale + (v > 0 ? 10 : -10)));
        return true;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX_, int mouseY_, float delta_) {
        int mx = mouseX_, my = mouseY_;
        if (!editing) g.fill(width / 2 - 165, 4, width / 2 + 165, height - 4, 0xF0101014);
        g.pose().pushMatrix();
        g.pose().translate(0, Math.max(0, 150 - (System.currentTimeMillis() - opened)) / 5f); // slide in
        super.extractRenderState(g, mouseX_, mouseY_, delta_);
        g.pose().popMatrix();
        g.centeredText(font, editing ? "Drag to move, scroll to resize, right-click color, middle-click background" : "BOTT CLIENT modules (right-click one for settings)", width / 2, 10, 0xFF2FE6D0);
    }
    @Override public void removed() { Mods.save(); }
    @Override public boolean isPauseScreen() { return false; }
}
