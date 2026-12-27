package com.dhaaankmk.minecraftmobilevr.render;

import com.dhaaankmk.minecraftmobilevr.Config;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

/** Lado a lado: desenha o quadro completo uma vez por olho e junta os dois na tela. */
public final class SbsRenderer {
    public enum Eye { MONO, LEFT, RIGHT }

    private static final LensCompositor COMPOSITOR = new LensCompositor();

    private static boolean splitting;
    private static Eye eye = Eye.MONO;
    private static int eyeWidth, eyeHeight;
    private static float lateralShift;

    private SbsRenderer() {}

    public static LensCompositor compositor() { return COMPOSITOR; }

    public static boolean shouldSplit() {
        return !splitting && Config.sbs();
    }

    public static int projectionWidth(int fullWidth) {
        return eye == Eye.MONO ? fullWidth : eyeWidth;
    }

    public static int projectionHeight(int fullHeight) {
        return eye == Eye.MONO ? fullHeight : eyeHeight;
    }

    public static float lateralShift() { return lateralShift; }

    public static void renderBothEyes(GameRenderer renderer, DeltaTracker delta, boolean renderLevel) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        EyeLayout layout = EyeLayout.compute();
        eyeWidth = layout.wPx(main.width);
        eyeHeight = layout.hPx(main.height);
        float halfIpd = Config.IPD.get() / 2000f;
        // textura do tamanho da tela: a reducao so acontece no desenho final, com mais nitidez
        COMPOSITOR.ensure(main.width, main.height);

        splitting = true;
        try {
            renderEye(renderer, delta, renderLevel, main, Eye.LEFT, halfIpd);
            renderEye(renderer, delta, renderLevel, main, Eye.RIGHT, -halfIpd);
            eye = Eye.MONO;
            lateralShift = 0f;
            COMPOSITOR.present(main, layout);
        } finally {
            eye = Eye.MONO;
            lateralShift = 0f;
            splitting = false;
        }
    }

    private static void renderEye(GameRenderer renderer, DeltaTracker delta, boolean renderLevel, RenderTarget main, Eye which, float shift) {
        eye = which;
        lateralShift = shift;
        main.bindWrite(true);
        RenderSystem.clear(16384 | 256, Minecraft.ON_OSX);
        renderer.render(delta, renderLevel);
        COMPOSITOR.capture(main, which == Eye.LEFT);
    }

}
