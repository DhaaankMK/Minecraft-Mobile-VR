package com.dhaaankmk.minecraftmobilevr;

import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

import com.dhaaankmk.minecraftmobilevr.tracking.AxisMode;
import com.dhaaankmk.minecraftmobilevr.tracking.CameraController;
import com.dhaaankmk.minecraftmobilevr.tracking.OneEuroFilter;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Menu F6: painel central com duas abas, fundo livre para ver o resultado na hora. */
public class VrScreen extends Screen {
    private static final int W = 150, GAP = 6, ROW = 21;
    private static final int ROWS = 7;

    private static int page;

    private final Screen parent;
    private int cell;

    public VrScreen(Screen parent) {
        super(Component.literal("Minecraft Mobile VR"));
        this.parent = parent;
    }

    private int left() { return width / 2 - W - GAP / 2; }
    private int top() { return (height - (ROWS + 3) * ROW) / 2; }

    @Override
    protected void init() {
        String[] names = {"IMAGEM", "VISUAL", "GIROSCOPIO"};
        for (int i = 0; i < names.length; i++) {
            int target = i;
            Button tab = Button.builder(Component.literal((page == i ? "> " : "") + names[i]), b -> {
                page = target;
                rebuildWidgets();
            }).size(100, ROW - 2).build();
            add(left() + i * 103, top() + ROW, tab);
        }
        cell = 0;
        if (page == 0) imageOptions();
        else if (page == 1) visualOptions();
        else gyroOptions();
        int bottom = top() + (ROWS + 2) * ROW;
        add(left(), bottom, button("Olhar para frente", () -> MinecraftMobileVRClient.recenter(minecraft.player)));
        add(left() + W + GAP, bottom, button("Salvar e fechar", this::onClose));
    }

    private void imageOptions() {
        toggle("Lado a lado", Config.SBS);
        option(button("Shinecon G10", this::shinecon));
        option(button("Oculos redondo", this::round));
        cycle(() -> "Borda: " + lower(Config.BORDER_SHAPE.get()), () ->
                Config.BORDER_SHAPE.set(next(Config.BorderShape.values(), Config.BORDER_SHAPE.get())));
        slider("Tamanho", 50, 100, 1, Config.IMAGE_SIZE.get(), v -> Config.IMAGE_SIZE.set((int) v));
        slider("Afastar imagens", -10, 10, 0.5, Config.IMAGE_SPACING.get(), v -> Config.IMAGE_SPACING.set(v));
        slider("Subir imagens", -15, 15, 0.5, Config.IMAGE_HEIGHT.get(), v -> Config.IMAGE_HEIGHT.set(v));
        slider("Campo de visao", 60, 120, 1, Config.FOV.get(), v -> Config.FOV.set((int) v));
        slider("Profundidade 3D", 0, 75, 1, Config.IPD.get(), v -> Config.IPD.set((int) v));
        slider("Curva da lente", 0, 60, 1, Config.CURVE.get(), v -> Config.CURVE.set((int) v));
        slider("Borda preta", 0, 100, 5, Config.BORDER.get(), v -> Config.BORDER.set((int) v));
    }

    private void visualOptions() {
        slider("Afastar interface", 0, 100, 5, Config.UI_DISTANCE.get(), v -> Config.UI_DISTANCE.set((int) v));
        slider("Cores vivas", 0, 100, 5, Config.VIVID.get(), v -> Config.VIVID.set((int) v));
        slider("Nitidez", 0, 100, 5, Config.SHARPNESS.get(), v -> Config.SHARPNESS.set((int) v));
        slider("Tamanho do HUD", 40, 150, 5, Config.HUD_SIZE.get(), v -> Config.HUD_SIZE.set((int) v));
        slider("Inventario/menus", 80, 180, 5, Config.SCREEN_SIZE.get(), v -> Config.SCREEN_SIZE.set((int) v));
        toggle("Balanco ao andar", Config.VIEW_BOB);
    }

    private void gyroOptions() {
        CameraController camera = CameraController.get();
        cycle(() -> "Controle: " + switch (camera.mode()) {
            case MOUSE -> "so mouse";
            case HEAD -> "so cabeca";
            case HYBRID -> "cabeca + mouse";
        }, () -> {
            camera.setMode(next(CameraController.LookMode.values(), camera.mode()));
            camera.recenter();
        });
        cycle(() -> "Giro brusco: " + lower(Config.TURN_GUARD.get()), () ->
                Config.TURN_GUARD.set(next(Config.TurnGuard.values(), Config.TURN_GUARD.get())));
        cycle(() -> "Suavizar: " + lower(Config.SMOOTHING.get()), () ->
                Config.SMOOTHING.set(next(OneEuroFilter.Level.values(), Config.SMOOTHING.get())));
        slider("Sensibilidade", 0.2, 3, 0.1, Config.SENSITIVITY.get(), v -> Config.SENSITIVITY.set(v));
        slider("Horizonte", -30, 30, 1, Config.HORIZON.get(), v -> Config.HORIZON.set((int) v));
        toggle("Inclinar cabeca", Config.ENABLE_ROLL);
        toggle("Inverter lados", Config.INVERT_YAW);
        toggle("Inverter cima/baixo", Config.INVERT_PITCH);
        toggle("Inverter inclinacao", Config.INVERT_ROLL);
        cycle(() -> "Celular: " + lower(Config.PHONE_SIDE.get()), () ->
                Config.PHONE_SIDE.set(next(AxisMode.values(), Config.PHONE_SIDE.get())));
    }

    private void shinecon() {
        Config.SBS.set(true);
        Config.IMAGE_SIZE.set(95);
        Config.IMAGE_SPACING.set(-1.0);
        Config.IMAGE_HEIGHT.set(0.0);
        Config.FOV.set(120);
        Config.IPD.set(75);
        Config.CURVE.set(60);
        Config.BORDER.set(100);
        Config.BORDER_SHAPE.set(Config.BorderShape.ARREDONDADA);
        Config.HUD_SIZE.set(90);
        Config.TURN_GUARD.set(Config.TurnGuard.NORMAL);
        Config.SMOOTHING.set(OneEuroFilter.Level.MEDIA);
        Config.SENSITIVITY.set(1.0);
        Config.HORIZON.set(0);
        Config.ENABLE_ROLL.set(true);
        Config.INVERT_YAW.set(false);
        Config.INVERT_PITCH.set(false);
        Config.INVERT_ROLL.set(false);
        Config.PHONE_SIDE.set(AxisMode.NORMAL);
        rebuildWidgets();
    }

    private void round() {
        Config.SBS.set(true);
        Config.IMAGE_SIZE.set(95);
        Config.IMAGE_SPACING.set(0.0);
        Config.IMAGE_HEIGHT.set(0.0);
        Config.FOV.set(90);
        Config.IPD.set(62);
        Config.CURVE.set(30);
        Config.BORDER.set(100);
        Config.BORDER_SHAPE.set(Config.BorderShape.REDONDA);
        rebuildWidgets();
    }

    private static String lower(Enum<?> value) {
        return value.name().toLowerCase();
    }

    private static <T> T next(T[] values, T current) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == current) return values[(i + 1) % values.length];
        }
        return values[0];
    }

    private Button button(String label, Runnable action) {
        return Button.builder(Component.literal(label), b -> action.run()).size(W, ROW - 2).build();
    }

    private void add(int x, int y, AbstractWidget widget) {
        widget.setPosition(x, y);
        addRenderableWidget(widget);
    }

    private void option(AbstractWidget widget) {
        add(left() + (cell % 2) * (W + GAP), top() + (2 + cell / 2) * ROW, widget);
        cell++;
    }

    private void cycle(Supplier<String> label, Runnable change) {
        option(Button.builder(Component.literal(label.get()), b -> {
            change.run();
            b.setMessage(Component.literal(label.get()));
        }).size(W, ROW - 2).build());
    }

    private void toggle(String name, ModConfigSpec.BooleanValue value) {
        cycle(() -> name + ": " + (value.get() ? "sim" : "nao"), () -> value.set(!value.get()));
    }

    private void slider(String name, double min, double max, double step, double current, DoubleConsumer set) {
        option(new AbstractSliderButton(0, 0, W, ROW - 2, Component.empty(), (current - min) / (max - min)) {
            {
                updateMessage();
            }

            private double real() {
                double v = min + Math.round(value * (max - min) / step) * step;
                return Math.round(Math.max(min, Math.min(max, v)) * 100) / 100.0;
            }

            @Override
            protected void updateMessage() {
                double v = real();
                setMessage(Component.literal(name + ": " + (step >= 1 ? String.valueOf((int) v) : String.valueOf(v))));
            }

            @Override
            protected void applyValue() {
                set.accept(real());
            }
        });
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = left() - 6, y = top() - 4;
        int w = W * 2 + GAP + 12, h = (ROWS + 3) * ROW + 6;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF39FF14);
        g.fill(x, y, x + w, y + h, 0xE0061406);
        g.drawCenteredString(font, "MINECRAFT MOBILE VR  v1.0.0", width / 2, top() + 4, 0x39FF14);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Config.SPEC.save();
        minecraft.setScreen(parent);
    }
}
