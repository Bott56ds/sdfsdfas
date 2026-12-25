package com.bottmc.client.mixin;
import com.bottmc.client.Mods;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(ScreenEffectRenderer.class)
public class LowFire {
    @ModifyArg(method = "renderFire", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 1, require = 0)
    private static float bott$low(float y) { return Mods.on("Low fire") ? y - 0.25f : y; }
}
