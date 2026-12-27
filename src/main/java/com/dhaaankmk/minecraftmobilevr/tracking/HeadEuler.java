package com.dhaaankmk.minecraftmobilevr.tracking;

/** Yaw/pitch/roll em graus no espaco da camera do Minecraft. */
public record HeadEuler(float yawDeg, float pitchDeg, float rollDeg) {
    public static final HeadEuler ZERO = new HeadEuler(0.0F, 0.0F, 0.0F);

    public boolean isFinite() {
        return Float.isFinite(yawDeg) && Float.isFinite(pitchDeg) && Float.isFinite(rollDeg);
    }
}
