package com.dhaaankmk.minecraftmobilevr.mixin;

import com.dhaaankmk.minecraftmobilevr.tracking.CameraController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.MouseHandler;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void minecraftmobilevr$lockMouseInHeadMode(double movementTime, CallbackInfo ci) {
        if (CameraController.get().locksMouseLook()) {
            ci.cancel();
        }
    }
}
