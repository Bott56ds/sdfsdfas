package com.bottmc.client.mixin;
import com.bottmc.client.*;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.renderer.item.*;
import net.minecraft.world.item.*;
@Mixin(ItemModelResolver.class)
public class Held {
    @Inject(method = "appendItemLayers", at = @At("HEAD"))
    private void bott$mark(CallbackInfo ci, @Local(argsOnly = true) ItemStackRenderState state,
            @Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) ItemDisplayContext ctx) {
        boolean hand = ctx.name().endsWith("_HAND");
        ((Scaled) state).bott$set(hand ? Bott.scale(stack.getItem()) : 1);
        var m = hand ? com.bottmc.client.Mods.position(stack.getItem()) : null;
        ((Scaled) state).bott$move(m == null ? 0 : m.ox / 20f, m == null ? 0 : m.oy / 20f);
    }
}
