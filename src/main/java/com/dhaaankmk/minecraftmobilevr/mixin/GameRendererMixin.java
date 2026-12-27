package com.dhaaankmk.minecraftmobilevr.mixin;

import com.dhaaankmk.minecraftmobilevr.Config;
import com.dhaaankmk.minecraftmobilevr.render.SbsRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    /** O quadro inteiro (mundo, HUD, inventario e menus) e desenhado uma vez para cada olho. */
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void minecraftmobilevr$stereo(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        if (!SbsRenderer.shouldSplit()) {
            return;
        }
        ci.cancel();
        SbsRenderer.renderBothEyes((GameRenderer) (Object) this, deltaTracker, renderLevel);
    }

    /** O desfoque de fundo dos menus cansa a vista no visor. */
    @Inject(method = "processBlurEffect", at = @At("HEAD"), cancellable = true, require = 0)
    private void minecraftmobilevr$noBlur(float partialTick, CallbackInfo ci) {
        if (Config.sbs()) ci.cancel();
    }

    /** O balanco ao andar causa enjoo em VR. */
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true, require = 0)
    private void minecraftmobilevr$noBob(PoseStack pose, float partialTick, CallbackInfo ci) {
        if (Config.sbs() && !Config.VIEW_BOB.get()) ci.cancel();
    }

    @Redirect(
            method = "getProjectionMatrix",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getWidth()I")
    )
    private int minecraftmobilevr$eyeAspectW(Window window) {
        return SbsRenderer.projectionWidth(window.getWidth());
    }

    @Redirect(
            method = "getProjectionMatrix",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getHeight()I")
    )
    private int minecraftmobilevr$eyeAspectH(Window window) {
        return SbsRenderer.projectionHeight(window.getHeight());
    }
}
