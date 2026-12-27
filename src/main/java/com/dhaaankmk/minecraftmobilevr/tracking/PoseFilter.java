package com.dhaaankmk.minecraftmobilevr.tracking;

/**
 * Deadzone + One Euro + previsao + atenuacao de roll perto do polo (±70–85°).
 * Portado de HeadTracker.cs.
 */
public final class PoseFilter {
    private final OneEuroFilter fy = new OneEuroFilter();
    private final OneEuroFilter fp = new OneEuroFilter();
    private final OneEuroFilter fr = new OneEuroFilter();

    private boolean hasAngles;
    private float lastRawYaw;
    private float lastRawRoll;
    private float yawUnwrapped;
    private float rollUnwrapped;
    private float lastPitch;
    private long lastNanos;
    private boolean hasTime;
    private OneEuroFilter.Level applied = null;

    private float rawYaw;
    private float rawPitch;
    private float rawRoll;
    private boolean hasRaw;

    public void reset() {
        fy.reset();
        fp.reset();
        fr.reset();
        hasAngles = false;
        hasTime = false;
        hasRaw = false;
    }

    public void applyLevel(OneEuroFilter.Level level) {
        if (level == applied) return;
        applied = level;
        fy.applyLevel(level);
        fp.applyLevel(level);
        fr.applyLevel(level);
    }

    public HeadEuler push(HeadEuler sample, float deadzoneDegrees, float predictionMs) {
        if (!sample.isFinite() || Float.isNaN(sample.yawDeg()) || Float.isNaN(sample.pitchDeg())) {
            return hasAngles ? predicted(predictionMs) : HeadEuler.ZERO;
        }
        float targetYaw = sample.yawDeg();
        float targetPitch = sample.pitchDeg();
        float targetRoll = sample.rollDeg();

        if (!hasRaw) {
            rawYaw = targetYaw;
            rawPitch = targetPitch;
            rawRoll = targetRoll;
            hasRaw = true;
        } else {
            if (Math.abs(wrap(targetYaw - rawYaw)) < deadzoneDegrees) targetYaw = rawYaw;
            else rawYaw = targetYaw;
            if (Math.abs(targetPitch - rawPitch) < deadzoneDegrees) targetPitch = rawPitch;
            else rawPitch = targetPitch;
            if (Math.abs(wrap(targetRoll - rawRoll)) < deadzoneDegrees) targetRoll = rawRoll;
            else rawRoll = targetRoll;
        }

        long now = System.nanoTime();
        float dt = 0.01f;
        double elapsed = 0.02;
        boolean gap = false;
        if (hasTime) {
            double sec = (now - lastNanos) / 1e9;
            elapsed = Math.max(sec, 0.02);
            if (sec > 0.25) {
                gap = true;
                fy.reset();
                fp.reset();
                fr.reset();
            }
            if (sec > 0.002 && sec < 0.05) dt = (float) sec;
        }
        lastNanos = now;
        hasTime = true;

        if (!hasAngles) {
            yawUnwrapped = targetYaw;
            rollUnwrapped = targetRoll;
            hasAngles = true;
        } else {
            // Salto impossivel para uma cabeca (falha do sensor): ignora em vez de girar a tela
            float turn = wrap(targetYaw - lastRawYaw);
            float limit = gap ? 30f : 20f + 800f * (float) Math.min(0.1, elapsed);
            if (Math.abs(turn) <= limit) yawUnwrapped += turn;
            rollUnwrapped += wrap(targetRoll - lastRawRoll);
        }
        lastRawYaw = targetYaw;
        lastRawRoll = targetRoll;
        lastPitch = targetPitch;

        fy.filter(yawUnwrapped, dt);
        fp.filter(targetPitch, dt);
        fr.filter(rollUnwrapped, dt);
        return predicted(predictionMs);
    }

    private HeadEuler predicted(float predictionMs) {
        float lead = Math.min(predictionMs, 100f) * 0.001f;
        float yaw = fy.value() + clamp(fy.velocity() * lead, -8f, 8f);
        float pitch = fp.value() + clamp(fp.velocity() * lead, -8f, 8f);
        float roll = fr.value() + clamp(fr.velocity() * lead, -8f, 8f);
        float ap = Math.abs(lastPitch);
        float fade = ap <= 70f ? 1f : (ap >= 85f ? 0f : (85f - ap) / 15f);
        roll = clamp(roll, -80f, 80f) * fade;
        return new HeadEuler(wrap(yaw), clamp(pitch, -89f, 89f), wrap(roll));
    }

    public static float wrap(float degrees) {
        float w = degrees % 360f;
        if (w >= 180f) w -= 360f;
        if (w < -180f) w += 360f;
        return w;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
