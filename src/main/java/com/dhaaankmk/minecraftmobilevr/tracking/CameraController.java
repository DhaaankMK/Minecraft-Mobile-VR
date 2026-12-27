package com.dhaaankmk.minecraftmobilevr.tracking;

import com.dhaaankmk.minecraftmobilevr.Config;
import com.dhaaankmk.minecraftmobilevr.MinecraftMobileVR;

import net.minecraft.client.player.LocalPlayer;

/**
 * MOUSE: celular ignorado. HEAD: so a cabeca. HYBRID: cabeca e mouse giram o mesmo olhar.
 * O yaw e CONTINUO (nunca pula de 180 para -180, o que fazia o jogo dar uma volta inteira) e
 * a velocidade da camera e limitada pela protecao contra giro brusco.
 */
public final class CameraController {
    public enum LookMode { MOUSE, HEAD, HYBRID }

    public record Look(float yaw, float pitch, float roll) {
    }

    private static final CameraController INSTANCE = new CameraController();

    // comeca em cabeca + mouse: funciona sem o celular e passa a acompanhar quando ele conecta
    private LookMode mode = LookMode.HYBRID;

    private boolean needsZero = true;
    private boolean snap = true;
    private float lastRawYaw, headYaw, zeroYaw;
    private float outYaw, outPitch, outRoll;
    private long lastNanos;

    private float appliedYaw, pitchOffset, lastSetPitch;
    private boolean pitchSet;

    private CameraController() {
    }

    public static CameraController get() { return INSTANCE; }
    public LookMode mode() { return mode; }
    public boolean headDrivesCamera() { return mode != LookMode.MOUSE; }
    public float roll() { return outRoll; }

    public boolean locksMouseLook() {
        return mode == LookMode.HEAD && TrackingService.get().pose().present();
    }

    public void setMode(LookMode next) {
        mode = next;
        MinecraftMobileVR.LOGGER.info("Modo de olhar: {}", mode);
    }

    public LookMode toggleMouseHead() {
        setMode(mode == LookMode.MOUSE ? LookMode.HEAD : LookMode.MOUSE);
        return mode;
    }

    public LookMode toggleHybrid() {
        setMode(mode == LookMode.HYBRID ? LookMode.HEAD : LookMode.HYBRID);
        return mode;
    }

    /** A direcao atual da cabeca vira a frente do corpo; cima/baixo vem da gravidade. */
    public void recenter() {
        needsZero = true;
        outYaw = outPitch = outRoll = 0f;
        appliedYaw = pitchOffset = 0f;
        pitchSet = false;
    }

    public void update(LocalPlayer player) {
        if (mode == LookMode.MOUSE) return;
        if (!updateHead()) {
            pitchSet = false;
            return;
        }

        // yaw por diferenca: o mouse soma naturalmente por cima
        float turn = outYaw - appliedYaw;
        appliedYaw = outYaw;
        player.setYRot(player.getYRot() + turn);
        player.yRotO += turn;

        if (mode == LookMode.HYBRID && pitchSet) pitchOffset += player.getXRot() - lastSetPitch;
        if (mode == LookMode.HEAD) pitchOffset = 0f;
        float pitch = Math.max(-90f, Math.min(90f, outPitch + pitchOffset));
        player.setXRot(pitch);
        player.xRotO = pitch;
        lastSetPitch = player.getXRot();
        pitchSet = true;

        player.setYHeadRot(player.getYRot());
        if (mode == LookMode.HEAD) {
            player.yBodyRot = player.getYRot();
            player.yBodyRotO = player.yRotO;
        }
    }

    private boolean updateHead() {
        TrackingSnapshot snapshot = TrackingService.get().pose();
        if (!snapshot.present() || !snapshot.euler().isFinite()) return false; // sem sinal: fica parado
        long now = System.nanoTime();
        HeadEuler euler = snapshot.euler();
        if (needsZero) {
            headYaw = zeroYaw = lastRawYaw = euler.yawDeg();
            needsZero = false;
            snap = true;
        } else {
            headYaw += PoseFilter.wrap(euler.yawDeg() - lastRawYaw);
            lastRawYaw = euler.yawDeg();
        }

        float sensitivity = Config.SENSITIVITY.get().floatValue();
        float step = snap ? 100000f
                : Config.TURN_GUARD.get().degreesPerSecond * Math.min(0.05f, (now - lastNanos) / 1e9f);
        snap = false;
        lastNanos = now;

        outYaw = towards(outYaw, (headYaw - zeroYaw) * sensitivity, step);
        outPitch = towards(outPitch, euler.pitchDeg() - Config.HORIZON.get(), step);
        outRoll = towards(outRoll, euler.rollDeg(), step);
        return true;
    }

    private static float towards(float current, float target, float step) {
        return current + Math.max(-step, Math.min(step, target - current));
    }

    public void shutdown() {
        mode = LookMode.HYBRID;
        recenter();
    }
}
