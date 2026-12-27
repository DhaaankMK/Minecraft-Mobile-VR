package com.dhaaankmk.minecraftmobilevr.render;

import com.dhaaankmk.minecraftmobilevr.Config;
import com.dhaaankmk.minecraftmobilevr.MinecraftMobileVR;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

/**
 * Cada olho e desenhado normalmente no buffer principal e COPIADO para uma textura (o Minecraft
 * volta a ligar o buffer principal no meio do renderLevel, entao desenhar direto em outra textura
 * perdia o mundo). No fim as duas texturas vao para a tela passando pelo shader da lente.
 */
public final class LensCompositor {
    public static final ResourceLocation LENS_SHADER_ID =
            ResourceLocation.fromNamespaceAndPath(MinecraftMobileVR.MODID, "lens");

    private static final int GL_READ_FRAMEBUFFER = 36008;
    private static final int GL_DRAW_FRAMEBUFFER = 36009;
    private static final int GL_COLOR_BUFFER_BIT = 16384;
    private static final int GL_LINEAR = 9729;

    private static ShaderInstance lensShader;

    private TextureTarget left;
    private TextureTarget right;

    public static void setLensShader(ShaderInstance shader) {
        lensShader = shader;
    }

    public void ensure(int eyeW, int eyeH) {
        RenderSystem.assertOnRenderThread();
        if (left != null && left.width == eyeW && left.height == eyeH) return;
        destroy();
        left = new TextureTarget(eyeW, eyeH, false, Minecraft.ON_OSX);
        right = new TextureTarget(eyeW, eyeH, false, Minecraft.ON_OSX);
        left.setFilterMode(GL_LINEAR);
        right.setFilterMode(GL_LINEAR);
    }

    public void destroy() {
        if (left != null) left.destroyBuffers();
        if (right != null) right.destroyBuffers();
        left = right = null;
    }

    public void capture(RenderTarget main, boolean leftEye) {
        TextureTarget target = leftEye ? left : right;
        GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER, target.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, target.width, target.height,
                GL_COLOR_BUFFER_BIT, GL_LINEAR);
    }

    public void present(RenderTarget main, EyeLayout layout) {
        int fullW = main.width;
        int fullH = main.height;
        main.bindWrite(true);
        RenderSystem.clearColor(0f, 0f, 0f, 1f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);

        int w = layout.wPx(fullW);
        int h = layout.hPx(fullH);
        int glY = fullH - layout.yPx(fullH) - h;
        draw(main, left, layout.leftPx(fullW), glY, w, h);
        draw(main, right, layout.rightPx(fullW), glY, w, h);
        main.bindWrite(true);
    }

    private void draw(RenderTarget main, TextureTarget src, int x, int y, int w, int h) {
        ShaderInstance shader = lensShader;
        if (shader == null) {
            // sem shader: copia simples, sem curva nem borda
            GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER, src.frameBufferId);
            GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, src.width, src.height, x, y, x + w, y + h,
                    GL_COLOR_BUFFER_BIT, GL_LINEAR);
            return;
        }
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.viewport(x, y, w, h);
        RenderSystem.setShader(() -> shader);
        shader.safeGetUniform("Curve").set(Config.CURVE.get() / 100f);
        shader.safeGetUniform("Aspect").set(w / (float) h);
        shader.safeGetUniform("Border").set(Config.BORDER.get() / 100f);
        shader.safeGetUniform("Round").set(Config.BORDER_SHAPE.get() == Config.BorderShape.REDONDA ? 1f : 0f);
        shader.safeGetUniform("Vivid").set(Config.VIVID.get() / 100f);
        shader.safeGetUniform("Sharp").set(Config.SHARPNESS.get() / 100f);
        RenderSystem.setShaderTexture(0, src.getColorTextureId());

        // coordenadas ja em -1..1: o vertex shader nao usa nenhuma matriz
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(-1f, -1f, 0f).setUv(0f, 0f);
        b.addVertex(1f, -1f, 0f).setUv(1f, 0f);
        b.addVertex(1f, 1f, 0f).setUv(1f, 1f);
        b.addVertex(-1f, 1f, 0f).setUv(0f, 1f);
        BufferUploader.drawWithShader(b.buildOrThrow());

        RenderSystem.enableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
