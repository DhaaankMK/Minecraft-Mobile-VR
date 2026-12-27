package com.dhaaankmk.minecraftmobilevr;

import com.dhaaankmk.minecraftmobilevr.tracking.AxisMode;
import com.dhaaankmk.minecraftmobilevr.tracking.OneEuroFilter;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Config CLIENT. O jeito facil de mudar e pelo menu (F6). Padroes pensados para o Shinecon G10. */
public final class Config {
    public enum BorderShape { ARREDONDADA, REDONDA }

    public enum TurnGuard {
        SUAVE(220f), NORMAL(400f), RAPIDA(650f), DESLIGADA(100000f);

        public final float degreesPerSecond;

        TurnGuard(float speed) { degreesPerSecond = speed; }
    }

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    static { B.push("imagem"); }
    public static final ModConfigSpec.BooleanValue SBS = B.define("sbs", false);
    public static final ModConfigSpec.IntValue IMAGE_SIZE = B.defineInRange("imageSize", 95, 50, 100);
    public static final ModConfigSpec.DoubleValue IMAGE_SPACING = B.defineInRange("imageSpacing", -1.0D, -10.0D, 10.0D);
    public static final ModConfigSpec.DoubleValue IMAGE_HEIGHT = B.defineInRange("imageHeight", 0.0D, -15.0D, 15.0D);
    public static final ModConfigSpec.IntValue FOV = B.defineInRange("fieldOfView", 120, 60, 120);
    public static final ModConfigSpec.IntValue IPD = B.defineInRange("depth3dMm", 75, 0, 75);
    public static final ModConfigSpec.IntValue CURVE = B.defineInRange("lensCurve", 60, 0, 60);
    public static final ModConfigSpec.IntValue BORDER = B.defineInRange("blackBorder", 100, 0, 100);
    public static final ModConfigSpec.EnumValue<BorderShape> BORDER_SHAPE = B.defineEnum("borderShape", BorderShape.ARREDONDADA);
    public static final ModConfigSpec.IntValue HUD_SIZE = B.defineInRange("hudSize", 90, 40, 150);
    public static final ModConfigSpec.IntValue SCREEN_SIZE = B.defineInRange("inventorySize", 130, 80, 180);
    public static final ModConfigSpec.IntValue UI_DISTANCE = B.defineInRange("interfaceDistance", 40, 0, 100);
    public static final ModConfigSpec.IntValue VIVID = B.defineInRange("vividColors", 35, 0, 100);
    public static final ModConfigSpec.IntValue SHARPNESS = B.defineInRange("sharpness", 40, 0, 100);
    public static final ModConfigSpec.BooleanValue VIEW_BOB = B.define("viewBobbingInVr", false);

    static { B.pop(); B.push("giroscopio"); }
    public static final ModConfigSpec.EnumValue<TurnGuard> TURN_GUARD = B.defineEnum("turnGuard", TurnGuard.NORMAL);
    public static final ModConfigSpec.EnumValue<OneEuroFilter.Level> SMOOTHING = B.defineEnum("smoothing", OneEuroFilter.Level.MEDIA);
    public static final ModConfigSpec.DoubleValue SENSITIVITY = B.defineInRange("sensitivity", 1.0D, 0.2D, 3.0D);
    public static final ModConfigSpec.IntValue HORIZON = B.defineInRange("horizonTrim", 0, -30, 30);
    public static final ModConfigSpec.DoubleValue PREDICTION_MS = B.defineInRange("predictionMs", 8.0D, 0.0D, 60.0D);
    public static final ModConfigSpec.BooleanValue ENABLE_ROLL = B.define("enableRoll", true);
    public static final ModConfigSpec.BooleanValue INVERT_YAW = B.define("invertYaw", false);
    public static final ModConfigSpec.BooleanValue INVERT_PITCH = B.define("invertPitch", false);
    public static final ModConfigSpec.BooleanValue INVERT_ROLL = B.define("invertRoll", false);
    public static final ModConfigSpec.EnumValue<AxisMode> PHONE_SIDE = B.defineEnum("phoneSide", AxisMode.NORMAL);

    static { B.pop(); B.push("rede"); }
    public static final ModConfigSpec.IntValue UDP_POSE_PORT = B.defineInRange("udpPosePort", 4242, 1, 65535);
    public static final ModConfigSpec.IntValue UDP_HANDS_PORT = B.defineInRange("udpHandsPort", 4243, 1, 65535);
    public static final ModConfigSpec.DoubleValue SIGNAL_TIMEOUT_SEC = B.defineInRange("signalTimeoutSec", 1.0D, 0.2D, 10.0D);

    static { B.pop(); }
    public static final ModConfigSpec SPEC = B.build();

    private Config() {}

    public static int posePort() { return UDP_POSE_PORT.get(); }
    public static int handsPort() { return UDP_HANDS_PORT.get(); }
    public static float signalTimeoutSec() { return SIGNAL_TIMEOUT_SEC.get().floatValue(); }
    public static AxisMode axisMode() { return PHONE_SIDE.get(); }
    public static int yawSign() { return INVERT_YAW.get() ? -1 : 1; }
    public static int pitchSign() { return INVERT_PITCH.get() ? -1 : 1; }
    public static int rollSign() { return INVERT_ROLL.get() ? -1 : 1; }
    /** Quanto a interface encolhe: menor na tela = parece mais longe e fica na parte nitida da lente. */
    public static float uiScale() { return 1f - UI_DISTANCE.get() / 200f; }
    public static boolean sbs() { return SPEC.isLoaded() && SBS.get(); }
}
