package com.bottmc.client.mixin;
import com.bottmc.client.Bott;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Locale;

// only your own tag, built from what the server sent; other players are untouched
@Mixin(AvatarRenderer.class)
public class Tag {
    @Unique private static String bott$logged = "";

    // a media rank shows as the word itself or as a pink badge or name colour
    @Unique private static boolean bott$media(Component c) {
        boolean[] found = {c.getString().toLowerCase(Locale.ROOT).contains("media") || c.getString().contains("ᴍᴇᴅɪᴀ")};
        for (Component part : com.bottmc.client.Parts.of(c)) {
            Style style = part.getStyle();
            if (style.getColor() == null) continue;
            int v = style.getColor().getValue(), r = v >> 16 & 255, g = v >> 8 & 255, b = v & 255;
            if (r > 200 && g < 170 && b > 120) found[0] = true;
        }
        return found[0];
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"), require = 0)
    private void bott$own(Avatar e, AvatarRenderState state, float t, CallbackInfo ci) {
        Minecraft c = Minecraft.getInstance();
        if (!Bott.show[7] || state.nameTag == null || c.player == null || e != c.player) return;
        String name = e.getName().getString();
        if (!Bott.show[8]) { state.nameTag = Component.literal(name); return; }
        Component team = e.getDisplayName(), tag = team;
        var info = c.player.connection.getPlayerInfo(c.player.getUUID());
        Component tab = info == null ? null : info.getTabListDisplayName();
        if (tab != null && team.getString().equals(name)) tag = tab;
        boolean media = bott$media(team) || tab != null && bott$media(tab);
        String debug = "[BOTT] own tag: " + team + " | tab: " + tab;
        if (!debug.equals(bott$logged)) System.out.println(bott$logged = debug);
        if (!media) { state.nameTag = tag; return; }
        MutableComponent out = Component.empty();
        for (Component part : com.bottmc.client.Parts.of(tag)) {
            Style style = part.getStyle();
            String text = part.getString();
            int at = text.indexOf(name);
            if (at < 0) out.append(Component.literal(text).setStyle(style));
            else {
                out.append(Component.literal(text.substring(0, at)).setStyle(style));
                out.append(Component.literal(name).setStyle(style.withColor(0xFF55CC).withBold(true).withShadowColor(0xFF401030)));
                out.append(Component.literal(text.substring(at + name.length())).setStyle(style));
            }
        }
        state.nameTag = out;
    }
}
