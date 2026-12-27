package com.dhaaankmk.minecraftmobilevr.tracking;

/**
 * One Euro Filter (Casiez et al.): suaviza parado, responde no movimento.
 * Portado de HeadTracker.cs do BonelabMobileVR.
 */
public final class OneEuroFilter {
    public enum Level {
        DESLIGADA,
        LEVE,
        MEDIA,
        FORTE
    }

    private float minCutoff = 4f;
    private float beta = 0.25f;
    private float dCutoff = 1f;
    private boolean bypass;

    private boolean init;
    private float x;
    private float dx;
    private float prev;

    public float value() {
        return x;
    }

    public float velocity() {
        return dx;
    }

    public void reset() {
        init = false;
        dx = 0f;
    }

    public void applyLevel(Level level) {
        switch (level) {
            case DESLIGADA -> {
                minCutoff = 100f;
                beta = 0f;
                bypass = true;
            }
            case MEDIA -> {
                minCutoff = 2f;
                beta = 0.15f;
                bypass = false;
            }
            case FORTE -> {
                minCutoff = 1f;
                beta = 0.08f;
                bypass = false;
            }
            default -> {
                minCutoff = 4f;
                beta = 0.25f;
                bypass = false;
            }
        }
    }

    public float filter(float v, float dt) {
        if (!init) {
            init = true;
            x = v;
            prev = v;
            dx = 0f;
            return v;
        }
        float dxRaw = (v - prev) / Math.max(dt, 1e-4f);
        prev = v;
        float aD = alpha(bypass ? 10f : dCutoff, dt);
        dx = aD * dxRaw + (1f - aD) * dx;
        if (bypass) {
            x = v;
            return x;
        }
        float cutoff = minCutoff + beta * Math.abs(dx);
        float a = alpha(cutoff, dt);
        x = a * v + (1f - a) * x;
        return x;
    }

    private static float alpha(float cutoff, float dt) {
        float tau = 1f / (2f * (float) Math.PI * Math.max(cutoff, 1e-4f));
        return 1f / (1f + tau / Math.max(dt, 1e-4f));
    }
}
