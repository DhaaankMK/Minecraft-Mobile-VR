package com.dhaaankmk.minecraftmobilevr.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.dhaaankmk.minecraftmobilevr.VrGui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;

/** Avisos do canto (conquistas, receitas) tambem vem para dentro da area visivel. */
@Mixin(ToastComponent.class)
public abstract class ToastMixin {
    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void minecraftmobilevr$toastPre(GuiGraphics graphics, CallbackInfo ci) {
        VrGui.toastPre(graphics);
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void minecraftmobilevr$toastPost(GuiGraphics graphics, CallbackInfo ci) {
        VrGui.toastPost(graphics);
    }
}
