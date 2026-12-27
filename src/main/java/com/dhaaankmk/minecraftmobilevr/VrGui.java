package com.dhaaankmk.minecraftmobilevr;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Ajusta HUD, inventario e menus para o visor: corrige o achatamento (cada olho e mais estreito
 * que a tela), traz para o centro da lente e desenha um cursor que aparece nos dois olhos.
 */
public final class VrGui {
    private static boolean active;
    private static float centerX, centerY, targetX, scaleX, scaleY;
    /** O chat fica colado no canto: e puxado para o meio (fracao da largura). */
    private static final float CHAT_SHIFT = 0.2f;
    private static boolean cursorHidden;

    private VrGui() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, VrGui::layerPre);
        NeoForge.EVENT_BUS.addListener(VrGui::layerPost);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, VrGui::screenPre);
        NeoForge.EVENT_BUS.addListener(VrGui::screenPost);
    }

    public static boolean active() { return active; }
    public static int mapX(int x) { return Math.round(targetX + (x - centerX) * scaleX); }
    public static int mapY(int y) { return Math.round(centerY + (y - centerY) * scaleY); }

    private static void push(GuiGraphics graphics, float size) {
        push(graphics, size * Config.uiScale(), 0f);
    }

    /** size = escala final; shift = quanto empurrar para a direita. */
    private static void push(GuiGraphics graphics, float size, float shift) {
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        // largura do olho = 0.5 * tamanho, altura = tamanho: a proporcao do olho e metade da tela
        float ratio = 0.5f;
        centerX = w / 2f;
        centerY = h / 2f;
        targetX = centerX + w * shift;
        scaleX = size;
        scaleY = size * ratio;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(targetX, centerY, 0f);
        pose.scale(scaleX, scaleY, 1f);
        pose.translate(-centerX, -centerY, 0f);
        active = true;
    }

    private static void pop(GuiGraphics graphics) {
        graphics.flush();
        graphics.pose().popPose();
        active = false;
    }

    private static boolean skip(String layer) {
        return layer.equals("camera_overlays") || layer.equals("sleep_overlay");
    }

    private static void layerPre(RenderGuiLayerEvent.Pre event) {
        String layer = event.getName().getPath();
        if (!Config.sbs() || skip(layer)) return;
        if (layer.equals("chat")) {
            push(event.getGuiGraphics(), 1f, CHAT_SHIFT); // mesma posicao da caixa de digitar
        } else {
            push(event.getGuiGraphics(), Config.HUD_SIZE.get() / 100f);
        }
    }

    private static void layerPost(RenderGuiLayerEvent.Post event) {
        if (active && !skip(event.getName().getPath())) pop(event.getGuiGraphics());
    }

    public static void toastPre(GuiGraphics graphics) {
        if (Config.sbs() && !active) push(graphics, Config.HUD_SIZE.get() / 100f);
    }

    public static void toastPost(GuiGraphics graphics) {
        if (active) pop(graphics);
    }

    private static void screenPre(ScreenEvent.Render.Pre event) {
        if (!Config.sbs()) return;
        if (event.getScreen() instanceof ChatScreen) {
            push(event.getGuiGraphics(), 1f, CHAT_SHIFT);
            return;
        }
        // o menu F6 ja e compacto; os outros (inclusive a tela inicial) usam o tamanho escolhido
        float size = event.getScreen() instanceof VrScreen ? 1f : Config.SCREEN_SIZE.get() / 100f;
        push(event.getGuiGraphics(), size);
    }

    private static void screenPost(ScreenEvent.Render.Post event) {
        if (!active) return;
        cursor(event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
        pop(event.getGuiGraphics());
    }

    private static void cursor(GuiGraphics g, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(0f, 0f, 900f);
        for (int i = 0; i < 9; i++) {
            g.fill(x, y + i, x + i / 2 + 2, y + i + 1, 0xFF000000);
        }
        for (int i = 1; i < 7; i++) {
            g.fill(x + 1, y + i, x + i / 2 + 1, y + i + 1, 0xFFFFFFFF);
        }
        g.pose().popPose();
    }

    /** Com SBS, o cursor do sistema nao bate com a imagem: esconde e usa o desenhado. */
    public static void updateCursor(Minecraft minecraft) {
        if (minecraft.screen == null) {
            cursorHidden = false; // o proprio jogo prende o mouse
            return;
        }
        long window = minecraft.getWindow().getWindow();
        if (Config.sbs()) {
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
            cursorHidden = true;
        } else if (cursorHidden) {
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
            cursorHidden = false;
        }
    }
}
