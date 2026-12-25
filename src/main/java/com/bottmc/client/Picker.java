package com.bottmc.client;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import java.util.*;

// icon search: sizeMode edits per-item sizes (no blocks), otherwise picks the auction item
public class Picker extends Screen {
    private final boolean sizeMode;
    private String query = "";
    private int scroll;
    private Item chosen;
    public Picker(boolean sizeMode) { super(Component.literal("Item search")); this.sizeMode = sizeMode; }

    private static String name(Item i) { return new ItemStack(i).getHoverName().getString(); }
    private List<Item> found() {
        List<Item> out = new ArrayList<>();
        for (Item i : BuiltInRegistries.ITEM) {
            if (i == Items.AIR || sizeMode && i instanceof BlockItem) continue;
            if (name(i).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) out.add(i);
        }
        return out;
    }
    private int cols() { return 12; }
    private int rows() { return Math.max(1, (height - 100) / 20); }
    private int gridX() { return width / 2 - cols() * 10; }

    @Override protected void init() {
        EditBox box = addRenderableWidget(new EditBox(font, width / 2 - 100, 22, 200, 18, Component.literal("Search")));
        box.setValue(query);
        box.setResponder(s -> { query = s; scroll = 0; });
        setInitialFocus(box);
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> minecraft.gui.setScreen(new Menu())).bounds(width / 2 + 106, 22, 50, 18).build());
        if (sizeMode && chosen != null) {
            String[] labels = {"Smaller", "Bigger", "Reset"};
            float[] step = {-0.1f, 0.1f, 0};
            for (int n = 0; n < 3; n++) {
                float d = step[n];
                addRenderableWidget(Button.builder(Component.literal(labels[n]), b -> {
                    String id = BuiltInRegistries.ITEM.getKey(chosen).toString();
                    if (d == 0) Bott.itemSizes.remove(id);
                    else Bott.itemSizes.put(id, Math.max(0.1f, Math.min(3f, Bott.itemSizes.getOrDefault(id, 1f) + d)));
                    Bott.save();
                }).bounds(width / 2 - 100 + n * 68, height - 26, 64, 20).build());
            }
        }
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX_, int mouseY_, float delta_) {
        g.fill(gridX() - 6, 6, gridX() + cols() * 20 + 6, height - 4, 0xE0101014);
        super.extractRenderState(g, mouseX_, mouseY_, delta_);
        g.centeredText(font, sizeMode ? "Pick an item to resize (blocks are hidden)" : "Pick the item to auction", width / 2, 10, 0xFF2FE6D0);
        List<Item> list = found();
        scroll = Math.max(0, Math.min(scroll, (list.size() - 1) / cols() - rows() + 1));
        String hover = null;
        for (int n = scroll * cols(); n < Math.min(list.size(), (scroll + rows()) * cols()); n++) {
            int x = gridX() + (n % cols()) * 20, y = 46 + (n / cols() - scroll) * 20;
            boolean over = mouseX_ >= x && mouseX_ < x + 20 && mouseY_ >= y && mouseY_ < y + 20;
            g.fill(x + 1, y + 1, x + 19, y + 19, list.get(n) == chosen ? 0xFF2FE6D0 : over ? 0xFF44454F : 0xFF25262E);
            g.item(new ItemStack(list.get(n)), x + 2, y + 2);
            if (over) hover = name(list.get(n));
        }
        String label = hover != null ? hover : chosen == null ? "" : name(chosen);
        if (sizeMode && hover == null && chosen != null)
            label += String.format(Locale.ROOT, ": %.1fx", Bott.itemSizes.getOrDefault(BuiltInRegistries.ITEM.getKey(chosen).toString(), 1f));
        g.centeredText(font, label, width / 2, height - 40, 0xFFFFFFFF);
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        int cx = (int) Math.floor((e.x() - gridX()) / 20), cy = (int) Math.floor((e.y() - 46) / 20);
        List<Item> list = found();
        int n = (scroll + cy) * cols() + cx;
        if (cx >= 0 && cx < cols() && cy >= 0 && cy < rows() && n < list.size()) {
            if (sizeMode) { chosen = list.get(n); rebuildWidgets(); }
            else { Menu.name = name(list.get(n)); minecraft.gui.setScreen(new Menu()); }
            return true;
        }
        return super.mouseClicked(e, doubled);
    }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { scroll += v > 0 ? -1 : 1; return true; }
    @Override public boolean isPauseScreen() { return false; }
}
