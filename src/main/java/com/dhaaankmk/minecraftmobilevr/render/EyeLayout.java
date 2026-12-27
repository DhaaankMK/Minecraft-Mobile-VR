package com.dhaaankmk.minecraftmobilevr.render;

import com.dhaaankmk.minecraftmobilevr.Config;

/** Retangulos dos olhos em fracoes da tela (y contado de cima). */
public record EyeLayout(float leftX, float rightX, float y, float eyeW, float eyeH) {
    public static EyeLayout compute() {
        float size = Config.IMAGE_SIZE.get() / 100f;
        float spacing = Config.IMAGE_SPACING.get().floatValue() / 100f;
        float height = Config.IMAGE_HEIGHT.get().floatValue() / 100f;
        float w = 0.5f * size;
        float left = 0.25f - w * 0.5f - spacing;
        float right = 0.75f - w * 0.5f + spacing;
        return new EyeLayout(left, right, (1f - size) * 0.5f - height, w, size);
    }

    public int leftPx(int fullW) { return Math.round(leftX * fullW); }
    public int rightPx(int fullW) { return Math.round(rightX * fullW); }
    public int yPx(int fullH) { return Math.round(y * fullH); }
    public int wPx(int fullW) { return Math.max(1, Math.round(eyeW * fullW)); }
    public int hPx(int fullH) { return Math.max(1, Math.round(eyeH * fullH)); }
}
