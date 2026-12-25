package com.bottmc.client;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class Huds {
    public static HudElement wrap(HudElement vanilla, BiConsumer<GuiGraphicsExtractor, Consumer<GuiGraphicsExtractor>> draw) {
        return (g, delta) -> draw.accept(g, g2 -> vanilla.extractRenderState(g2, delta));
    }
}
