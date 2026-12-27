package com.dhaaankmk.minecraftmobilevr;

import org.lwjgl.glfw.GLFW;

import com.dhaaankmk.minecraftmobilevr.tracking.CameraController;
import com.dhaaankmk.minecraftmobilevr.tracking.ConnectionState;
import com.dhaaankmk.minecraftmobilevr.tracking.TrackingService;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import com.dhaaankmk.minecraftmobilevr.render.LensCompositor;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import java.io.IOException;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

@Mod(value = MinecraftMobileVR.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = MinecraftMobileVR.MODID, value = Dist.CLIENT)
public class MinecraftMobileVRClient {
    public static KeyMapping KEY_MENU;
    public static KeyMapping KEY_HANDS;
    public static KeyMapping KEY_RECENTER;
    public static KeyMapping KEY_TOGGLE_HEAD;
    public static KeyMapping KEY_HYBRID;

    public MinecraftMobileVRClient(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new VrScreen(parent));
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        MinecraftMobileVR.LOGGER.info("MinecraftMobileVR client setup (lente + HUD estereo + UVR1)");
        NeoForge.EVENT_BUS.addListener(MinecraftMobileVRClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(MinecraftMobileVRClient::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(MinecraftMobileVRClient::onRenderFrame);
        VrGui.register();
        VrCommands.register();
        NeoForge.EVENT_BUS.addListener(MinecraftMobileVRClient::onFov);
        NeoForge.EVENT_BUS.addListener(MinecraftMobileVRClient::onGameShuttingDown);
        event.enqueueWork(() -> TrackingService.get().start());
    }

    @SubscribeEvent
    static void registerKeys(RegisterKeyMappingsEvent event) {
        KEY_MENU = new KeyMapping("key.minecraftmobilevr.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, "key.categories.minecraftmobilevr");
        event.register(KEY_MENU);
        KEY_HANDS = new KeyMapping("key.minecraftmobilevr.hands", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, "key.categories.minecraftmobilevr");
        KEY_RECENTER = new KeyMapping("key.minecraftmobilevr.recenter", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F8, "key.categories.minecraftmobilevr");
        KEY_TOGGLE_HEAD = new KeyMapping("key.minecraftmobilevr.toggle_head", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F9, "key.categories.minecraftmobilevr");
        KEY_HYBRID = new KeyMapping("key.minecraftmobilevr.hybrid", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F10, "key.categories.minecraftmobilevr");
        event.register(KEY_HANDS);
        event.register(KEY_RECENTER);
        event.register(KEY_TOGGLE_HEAD);
        event.register(KEY_HYBRID);
    }

    @SubscribeEvent
    static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), LensCompositor.LENS_SHADER_ID, DefaultVertexFormat.POSITION_TEX),
                    LensCompositor::setLensShader
            );
        } catch (Exception e) {
            MinecraftMobileVR.LOGGER.error("Falha ao registrar shader de lente (SBS segue sem barrel): {}", e.toString());
        }
    }

    @SubscribeEvent
    static void onConfig(ModConfigEvent event) {
        if (event.getConfig().getSpec() == Config.SPEC) {
            TrackingService.get().onConfigChanged();
        }
    }

    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        TrackingService.get().tickConnectionWatchdog();
        LocalPlayer player = minecraft.player;
        CameraController camera = CameraController.get();

        while (KEY_MENU != null && KEY_MENU.consumeClick()) {
            if (minecraft.screen == null) minecraft.setScreen(new VrScreen(null));
        }
        while (KEY_HANDS != null && KEY_HANDS.consumeClick()) {
            boolean next = !TrackingService.get().handsEnabled();
            TrackingService.get().setHandsEnabled(next);
            tell(player, next ? "message.minecraftmobilevr.hands_on" : "message.minecraftmobilevr.hands_off");
        }
        while (KEY_RECENTER != null && KEY_RECENTER.consumeClick()) {
            recenter(player);
        }
        while (KEY_TOGGLE_HEAD != null && KEY_TOGGLE_HEAD.consumeClick()) {
            CameraController.LookMode mode = camera.toggleMouseHead();
            recenter(player);
            tell(player, modeMessage(mode));
        }
        while (KEY_HYBRID != null && KEY_HYBRID.consumeClick()) {
            CameraController.LookMode mode = camera.toggleHybrid();
            if (mode == CameraController.LookMode.HYBRID) TrackingService.get().reconnect();
            recenter(player);
            tell(player, modeMessage(mode));
        }

        if (TrackingService.get().consumeRecenter()) {
            recenter(player);
        }

    }

    /** Olhar para frente: horizonte reto, mantendo o rumo do corpo. */
    public static void recenter(LocalPlayer player) {
        if (player == null) return;
        player.setXRot(0f);
        player.xRotO = 0f;
        CameraController.get().recenter();
        tell(player, "message.minecraftmobilevr.recenter");
    }

    static void onFov(ViewportEvent.ComputeFov event) {
        LocalPlayer player = Minecraft.getInstance().player;
        boolean spyglass = player != null && player.isScoping(); // a luneta continua aproximando
        if (Config.sbs() && !spyglass && event.usedConfiguredFov()) event.setFOV(Config.FOV.get());
    }

    /** Uma vez por quadro: a cabeca gira o PROPRIO jogador (olhar, mira e andar vao juntos). */
    static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        VrGui.updateCursor(minecraft);
        if (minecraft.player != null && !minecraft.isPaused()) {
            CameraController.get().update(minecraft.player);
        }
    }

    static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        CameraController camera = CameraController.get();
        if (camera.headDrivesCamera()) event.setRoll(camera.roll());
    }

    static void onGameShuttingDown(GameShuttingDownEvent event) {
        CameraController.get().shutdown();
        TrackingService.get().shutdown();
        com.dhaaankmk.minecraftmobilevr.render.SbsRenderer.compositor().destroy();
    }

    private static String modeMessage(CameraController.LookMode mode) {
        return switch (mode) {
            case MOUSE -> "message.minecraftmobilevr.mode.mouse";
            case HEAD -> "message.minecraftmobilevr.mode.head";
            case HYBRID -> "message.minecraftmobilevr.mode.hybrid";
        };
    }

    private static void tell(LocalPlayer player, String key) {
        if (player != null) player.displayClientMessage(Component.translatable(key), true);
    }
}
