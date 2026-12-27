package com.dhaaankmk.minecraftmobilevr;

import com.dhaaankmk.minecraftmobilevr.tracking.AxisMode;
import com.dhaaankmk.minecraftmobilevr.tracking.CameraController;
import com.dhaaankmk.minecraftmobilevr.tracking.OneEuroFilter;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.event.ClientChatEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** /vr e /mmvr abrem o menu. As palavras secretas do chat nao sao enviadas ao servidor. */
public final class VrCommands {
    private static boolean openMenu;

    private VrCommands() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VrCommands::commands);
        NeoForge.EVENT_BUS.addListener(VrCommands::chat);
        NeoForge.EVENT_BUS.addListener(VrCommands::tick);
    }

    private static void commands(RegisterClientCommandsEvent event) {
        for (String name : new String[] {"vr", "mmvr"}) {
            event.getDispatcher().register(Commands.literal(name).executes(context -> {
                openMenu = true; // abre no proximo tick, depois que o chat fechar
                return 1;
            }));
        }
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (openMenu && minecraft.screen == null) {
            openMenu = false;
            minecraft.setScreen(new VrScreen(null));
        }
    }

    private static void chat(ClientChatEvent event) {
        String word = event.getMessage().trim().toLowerCase(java.util.Locale.ROOT);
        if (word.equals("!dhaaankmk")) {
            event.setCanceled(true);
            creatorPreset();
            secret("message.minecraftmobilevr.egg.preset");
        } else if (word.equals("!mmvr")) {
            event.setCanceled(true);
            secret("message.minecraftmobilevr.egg.hello");
        }
    }

    private static void secret(String key) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        player.displayClientMessage(Component.translatable(key), false);
        player.playSound(SoundEvents.PLAYER_LEVELUP, 1f, 1f);
    }

    /** O preset do criador (DhaaankMK). */
    private static void creatorPreset() {
        Config.SBS.set(true);
        Config.BORDER_SHAPE.set(Config.BorderShape.ARREDONDADA);
        Config.IMAGE_SIZE.set(94);
        Config.IMAGE_SPACING.set(-3.0);
        Config.IMAGE_HEIGHT.set(0.0);
        Config.FOV.set(120);
        Config.IPD.set(75);
        Config.CURVE.set(60);
        Config.BORDER.set(100);
        Config.UI_DISTANCE.set(60);
        Config.VIVID.set(100);
        Config.SHARPNESS.set(40);
        Config.HUD_SIZE.set(120);
        Config.SCREEN_SIZE.set(140);
        Config.VIEW_BOB.set(true);
        Config.TURN_GUARD.set(Config.TurnGuard.NORMAL);
        Config.SMOOTHING.set(OneEuroFilter.Level.MEDIA);
        Config.SENSITIVITY.set(1.0);
        Config.HORIZON.set(0);
        Config.ENABLE_ROLL.set(true);
        Config.INVERT_YAW.set(false);
        Config.INVERT_PITCH.set(false);
        Config.INVERT_ROLL.set(false);
        Config.PHONE_SIDE.set(AxisMode.NORMAL);
        Config.SPEC.save();
        CameraController.get().setMode(CameraController.LookMode.MOUSE);
        CameraController.get().recenter();
    }
}
