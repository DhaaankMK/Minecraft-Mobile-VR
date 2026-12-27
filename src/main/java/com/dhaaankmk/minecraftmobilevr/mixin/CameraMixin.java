package com.dhaaankmk.minecraftmobilevr.mixin;

import com.dhaaankmk.minecraftmobilevr.render.SbsRenderer;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow public abstract Vec3 getPosition();
    @Shadow public abstract Vector3f getLeftVector();
    @Shadow protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "setup", at = @At("RETURN"))
    private void minecraftmobilevr$ipdOffset(
            BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci
    ) {
        float shift = SbsRenderer.lateralShift();
        if (shift == 0.0F) return;
        Vector3f left = this.getLeftVector();
        Vec3 pos = this.getPosition();
        this.setPosition(pos.x + left.x * shift, pos.y + left.y * shift, pos.z + left.z * shift);
    }
}
