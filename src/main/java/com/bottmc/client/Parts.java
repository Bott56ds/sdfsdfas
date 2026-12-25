package com.bottmc.client;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import java.util.ArrayList;
import java.util.List;

// splits a component into pieces that each carry their full style
public final class Parts {
    public static List<Component> of(Component text) {
        List<Component> out = new ArrayList<>();
        add(out, text, Style.EMPTY);
        return out;
    }

    private static void add(List<Component> out, Component c, Style parent) {
        Style style = c.getStyle().applyTo(parent);
        String own = MutableComponent.create(c.getContents()).getString();
        if (!own.isEmpty()) out.add(Component.literal(own).setStyle(style));
        for (Component sibling : c.getSiblings()) add(out, sibling, style);
    }
}
