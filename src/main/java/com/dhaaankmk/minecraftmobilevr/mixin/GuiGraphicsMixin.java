package com.dhaaankmk.minecraftmobilevr.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.dhaaankmk.minecraftmobilevr.VrGui;

import net.minecraft.client.gui.GuiGraphics;

/** Recortes (listas, boneco do inventario) acompanham a mesma escala da interface. */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {
    @Unique
    private boolean minecraftmobilevr$mapping;

    @Inject(method = "enableScissor", at = @At("HEAD"), cancellable = true)
    private void minecraftmobilevr$scissor(int minX, int minY, int maxX, int maxY, CallbackInfo ci) {
        if (!VrGui.active() || minecraftmobilevr$mapping) return;
        ci.cancel();
        minecraftmobilevr$mapping = true;
        ((GuiGraphics) (Object) this).enableScissor(VrGui.mapX(minX), VrGui.mapY(minY), VrGui.mapX(maxX), VrGui.mapY(maxY));
        minecraftmobilevr$mapping = false;
    }

    @Inject(method = "containsPointInScissor", at = @At("HEAD"), cancellable = true, require = 0)
    private void minecraftmobilevr$pointInScissor(int x, int y, CallbackInfoReturnable<Boolean> cir) {
        if (!VrGui.active() || minecraftmobilevr$mapping) return;
        minecraftmobilevr$mapping = true;
        cir.setReturnValue(((GuiGraphics) (Object) this).containsPointInScissor(VrGui.mapX(x), VrGui.mapY(y)));
        minecraftmobilevr$mapping = false;
    }
}
