package com.bottmc.client;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Menu extends Screen {
    private static final String[] TABS = {"Sizes", "Auction", "HUD", "Glint", "Settings", "Crosshair"};
    private static int tab;
    private boolean binding, editBoard;
    private final java.util.List<Button> styled = new java.util.ArrayList<>();
    private static String price = "";
    static String name = "";
    private String note = "", secs = "60";
    private EditBox nameBox, priceBox;
    public Menu() { super(Component.literal("BOTT CLIENT")); }

    private Button button(String text, int x, int y, int w, Runnable run) {
        Button b = addRenderableWidget(Button.builder(Component.literal(text), p -> run.run()).bounds(x, y, w, 20).build());
        b.setAlpha(0f); // still clickable; drawn as a card in card()
        styled.add(b);
        return b;
    }

    @Override
    protected void init() {
        styled.clear();
        int left = (int) (width / zoom()) / 2 - 160, top = (int) (height / zoom()) / 2 - 100, x = left + 100;
        for (int i = 0; i < TABS.length; i++) {
            int n = i;
            if (i != 3) button((tab == i ? "> " : "") + TABS[i], left + 8, top + 34 + (i > 3 ? i - 1 : i) * 20, 78, () -> { tab = n; binding = false; editBoard = false; note = ""; rebuildWidgets(); });
        }
        button("Modules", left + 324, top, 66, () -> minecraft.gui.setScreen(new ModScreen()));
        if (tab == 0) for (int i = 0; i < 4; i++) {
            int n = i;
            addRenderableWidget(new AbstractSliderButton(x, top + 34 + i * 24, 210, 20, Component.empty(), Bott.size[i] / 3.0) {
                { updateMessage(); }
                @Override protected void updateMessage() { setMessage(Component.literal(String.format(Locale.ROOT, "%s: %.2fx", Bott.SIZES[n], Bott.size[n]))); }
                @Override protected void applyValue() { Bott.size[n] = Math.round(value * 300) / 100f; }
            });
        }
        if (tab == 0) addRenderableWidget(new AbstractSliderButton(x, top + 130, 210, 20, Component.empty(), Bott.pop) {
            { updateMessage(); }
            @Override protected void updateMessage() { setMessage(Component.literal(Bott.pop == 0 ? "Totem pop: OFF" : String.format(Locale.ROOT, "Totem pop: %.2fx", Bott.pop))); }
            @Override protected void applyValue() { Bott.pop = Math.round(value * 100) / 100f; }
        });
        if (tab == 1) {
            nameBox = addRenderableWidget(new EditBox(font, x, top + 44, 130, 20, Component.literal("Item")));
            nameBox.setValue(name);
            nameBox.setResponder(s -> name = s);
            button("Search items", left + 100, top + 176, 210, () -> minecraft.gui.setScreen(new Picker(false)));
            button("Held item", x + 134, top + 44, 76, () -> {
                var held = minecraft.player.getMainHandItem();
                if (!held.isEmpty()) nameBox.setValue(held.getHoverName().getString());
            });
            priceBox = addRenderableWidget(new EditBox(font, x, top + 80, 130, 20, Component.literal("Minimum")));
            priceBox.setValue(price);
            priceBox.setResponder(s -> price = s);
            var time = addRenderableWidget(new EditBox(font, x + 134, top + 80, 76, 20, Component.literal("Seconds")));
            time.setValue(secs);
            time.setResponder(s -> secs = s);
            button("Start auction", x, top + 106, 103, this::start);
            button("End auction", x + 107, top + 106, 103, Bott::finish);
        }
        if (tab == 2 && editBoard) {
            String[] names = {"Size %", "Move left/right", "Move up/down"};
            int[] lo = {50, -300, -150}, hi = {200, 0, 150};
            for (int i = 0; i < 3; i++) {
                int n = i;
                addRenderableWidget(new AbstractSliderButton(x, top + 28 + i * 22, 210, 20, Component.empty(), (Bott.board[n] - lo[n]) / (double) (hi[n] - lo[n])) {
                    { updateMessage(); }
                    @Override protected void updateMessage() { setMessage(Component.literal(names[n] + ": " + Bott.board[n])); }
                    @Override protected void applyValue() { Bott.board[n] = lo[n] + (int) Math.round(value * (hi[n] - lo[n])); }
                });
            }
            button("Scoreboard: " + (Bott.board[3] == 0 ? "ON" : "OFF"), x, top + 94, 210, () -> { Bott.board[3] ^= 1; rebuildWidgets(); });
            button("Reset", x, top + 116, 103, () -> { Bott.board[0] = 100; Bott.board[1] = 0; Bott.board[2] = 0; Bott.board[3] = 0; rebuildWidgets(); });
            button("Back", x + 107, top + 116, 103, () -> { editBoard = false; rebuildWidgets(); });
            String[] stat = {"Money", "Shards", "Kills", "Deaths", "Time"};
            for (int i = 0; i < 5; i++) {
                int n = i;
                button(stat[i] + ": " + (Bott.stats[i] ? "ON" : "OFF"), x + (i % 3) * 71, top + 142 + (i / 3) * 22, 68,
                        () -> { Bott.stats[n] = !Bott.stats[n]; rebuildWidgets(); });
            }
        } else if (tab == 2) {
            button("Edit scoreboard", x, top + 186, 210, () -> { editBoard = true; rebuildWidgets(); });
            button("All info: " + (Bott.hud ? "ON" : "OFF"), x, top + 28, 210, () -> { Bott.hud = !Bott.hud; rebuildWidgets(); });
            for (int i = 0; i < Bott.SHOW.length; i++) {
                int n = i;
                button(Bott.SHOW[i] + ": " + (Bott.show[i] ? "ON" : "OFF"), x + (i % 2) * 107, top + 52 + (i / 2) * 22, 103,
                        () -> { Bott.show[n] = !Bott.show[n]; rebuildWidgets(); });
            }
            button("Payment effects ($1M+): " + (Bott.fx ? "ON" : "OFF"), x, top + 164, 210, () -> { Bott.fx = !Bott.fx; rebuildWidgets(); });
        }
        if (tab == 5) {
            int[] c = Bott.cross;
            button("Custom: " + (c[8] == 1 ? "ON" : "OFF"), x, top + 28, 103, () -> { c[8] ^= 1; rebuildWidgets(); });
            button("Outline: " + (c[7] == 1 ? "ON" : "OFF"), x + 107, top + 28, 103, () -> { c[7] ^= 1; rebuildWidgets(); });
            button("Style: " + Bott.STYLES[c[0]], x, top + 48, 210, () -> { c[0] = (c[0] + 1) % Bott.STYLES.length; rebuildWidgets(); });
            String[] names = {"Size", "Gap", "Thickness", "Red", "Green", "Blue"};
            int[] max = {20, 12, 6, 255, 255, 255};
            for (int i = 0; i < 6; i++) {
                int n = i;
                addRenderableWidget(new AbstractSliderButton(x, top + 68 + i * 20, 210, 20, Component.empty(), c[n + 1] / (double) max[n]) {
                    { updateMessage(); }
                    @Override protected void updateMessage() { setMessage(Component.literal(names[n] + ": " + c[n + 1])); }
                    @Override protected void applyValue() { c[n + 1] = (int) Math.round(value * max[n]); }
                });
            }
        }
        if (tab == 4) button(binding ? "Press a key..." : "Menu key: " + Bott.key.getTranslatedKeyMessage().getString(), x, top + 34, 210, () -> { binding = true; rebuildWidgets(); });
    }

    private void say(String s) { minecraft.player.connection.sendChat(s.length() > 256 ? s.substring(0, 256) : s); }

    private void start() {
        var m = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)([kKmMbB]?)").matcher(price.trim());
        if (name.isBlank() || !m.matches()) { note = "Enter an item and a minimum like 5m"; return; }
        Bott.item = name.trim(); Bott.min = Bott.amount(m.group(1), m.group(2)); Bott.best = 0; Bott.leader = null; Bott.paid.clear();
        say("AUCTION: " + Bott.item + ", min " + price.trim() + ". Bid with /pay " + minecraft.getUser().getName() + " amount");
        Bott.endAt = secs.trim().matches("[1-9]\\d{0,4}") ? System.currentTimeMillis() + Long.parseLong(secs.trim()) * 1000 : 0;
        note = Bott.endAt == 0 ? "Started, no time limit" : "Started for " + secs.trim() + "s";
    }

    // menu size multiplier
    private float zoom() { return 1f; }

    private net.minecraft.client.input.MouseButtonEvent unzoom(net.minecraft.client.input.MouseButtonEvent e) {
        return new net.minecraft.client.input.MouseButtonEvent(e.x() / zoom(), e.y() / zoom(), e.buttonInfo());
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean doubled) { return super.mouseClicked(unzoom(e), doubled); }
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e) { return super.mouseReleased(unzoom(e)); }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e, double dx, double dy) { return super.mouseDragged(unzoom(e), dx / zoom(), dy / zoom()); }

    private void openEhxy() {
        try {
            var ctor = Class.forName("com.donutpay.SettingsScreen").getDeclaredConstructors()[0];
            ctor.setAccessible(true);
            minecraft.gui.setScreen((Screen) ctor.newInstance(this));
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (!binding) return super.keyPressed(e);
        if (e.key() != InputConstants.KEY_ESCAPE) {
            Bott.key.setKey(InputConstants.Type.KEYBOARD.getOrCreate(e.key()));
            KeyMapping.resetMapping();
            minecraft.options.save();
        }
        binding = false;
        rebuildWidgets();
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX_, int mouseY_, float delta_) {
        int mx = mouseX_, my = mouseY_;
        int left = (int) (width / zoom()) / 2 - 160, top = (int) (height / zoom()) / 2 - 100;
        g.pose().pushMatrix();
        g.pose().scale(zoom(), zoom());
        g.fill(left, top, left + 320, top + 200, 0xF0101014);
        g.fill(left, top, left + 92, top + 200, 0xFF18181E);
        g.fill(left, top, left + 320, top + 2, 0xFF2FE6D0);
        if (Hub.menuOn && Hub.theme == 20) {
            Scenery.draw(g, left, top, 320, 200, 10);
            Scenery.lights(g, left, top, 320);
        }
        super.extractRenderState(g, mouseX_, mouseY_, delta_);
        for (Button btn : styled) card(g, btn);
        String user = minecraft.getUser().getName();
        g.fill(left + 4, top + 176, left + 88, top + 198, 0xFF101014);
        Face.draw(g, left + 7, top + 179, 16);
        g.pose().pushMatrix();
        g.pose().translate(left + 26, top + 184);
        g.pose().scale(0.75f, 0.75f);
        g.text(font, user + " 🤖", 0, 0, 0xFFFFFFFF);
        g.pose().popMatrix();
        if (tab == 4) {
        }
        if (tab == 5) Bott.drawCross(g, left + 290, top + 15);
        if (tab == 1) {
            int y = top + 147;
            for (var p : Bott.paid.entrySet()) {
                if (y > top + 168) break;
                long back = p.getValue() - (p.getKey().equals(Bott.leader) ? Bott.best : 0);
                if (back <= 0) continue;
                g.text(font, "Refund " + p.getKey() + ": " + back, left + 100, y, 0xFFFFAA55);
                y += 10;
            }
        }
        g.text(font, "BOTT CLIENT", left + 10, top + 12, 0xFF3CFF8F);
        g.text(font, "Hello, " + minecraft.getUser().getName(), left + 100, top + 12, 0xFFFFFFFF);
        if (tab != 5) {
            var info = minecraft.player.connection.getPlayerInfo(minecraft.player.getUUID());
            String stats = minecraft.getFps() + " FPS  " + Ping.get() + " ms";
            g.text(font, stats, left + 312 - font.width(stats), top + 12, 0xFF3CFF8F);
        }
        g.fill(left + 98, top + 25, left + 314, top + 26, 0x602FE6D0);
        long t = System.currentTimeMillis();
        for (int i = 0; i < 25; i++) { // falling snow
            int sx = left + 4 + (i * 83) % 312, sy = top + 4 + (int) ((t / (40 + i % 5 * 12) + i * 47) % 192);
            g.fill(sx, sy, sx + 1, sy + 1, 0x90FFFFFF);
        }
        if (tab == 1) {
            g.text(font, "Item (any name)", left + 100, top + 33, 0xFFAAAAAA);
            g.text(font, "Minimum bid (500k, 5m)", left + 100, top + 69, 0xFFAAAAAA);
            g.text(font, note, left + 100, top + 134, 0xFF2FE6D0);
        }
        g.pose().popMatrix();
    }

    private void card(GuiGraphicsExtractor g, Button b) {
        String label = b.getMessage().getString();
        int x = b.getX(), y = b.getY(), w = b.getWidth();
        boolean side = w == 78, selected = label.startsWith("> "), on = label.endsWith(": ON");
        boolean toggle = on || label.endsWith(": OFF");
        if (selected) label = label.substring(2);
        if (toggle) label = label.substring(0, label.lastIndexOf(':'));
        int bg = b.isHovered() ? 0xFF30303C : selected ? 0xFF24343A : side ? 0x00000000 : 0xFF202028;
        g.fill(x + 1, y, x + w - 1, y + 20, bg);
        g.fill(x, y + 1, x + 1, y + 19, bg);
        g.fill(x + w - 1, y + 1, x + w, y + 19, bg);
        if (selected) g.fill(x, y + 3, x + 2, y + 17, 0xFF2FE6D0);
        if (side) {
            var icon = switch (label) {
                case "Sizes" -> Items.TOTEM_OF_UNDYING;
                case "Auction" -> Items.GOLD_INGOT;
                case "HUD" -> Items.CLOCK;
                case "Glint" -> Items.ENCHANTED_BOOK;
                case "Settings" -> Items.COMPARATOR;
                case "Crosshair" -> Items.TARGET;
                default -> Items.EMERALD;
            };
            g.item(new ItemStack(icon), x + 3, y + 2);
        }
        g.text(font, label, x + (side ? 22 : 5), y + 6, selected ? 0xFF2FE6D0 : 0xFFFFFFFF);
        if (toggle) {
            int sx = x + w - 19;
            g.fill(sx, y + 6, sx + 15, y + 14, on ? 0xFF2FE6D0 : 0xFF55555F);
            int knob = on ? sx + 8 : sx + 1;
            g.fill(knob, y + 7, knob + 6, y + 13, 0xFFFFFFFF);
        }
    }

    @Override public void removed() { Bott.save(); }
    @Override public boolean isPauseScreen() { return false; }
}
