package dev.rahatrind.hitselecthelper;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

final class TimingSettingsScreen extends Screen {
    private final Screen parent;

    TimingSettingsScreen(Screen parent) {
        super(Component.translatable("screen.hitselect_helper.tuning_title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int sliderWidth = Math.min(320, width - 40);
        int sliderX = (width - sliderWidth) / 2;
        int firstY = 45;
        int step = 31;

        addSlider(sliderX, firstY, sliderWidth, "Min delay", "Lower end of the helper delay range.", 0, 500, () -> HitSelectHelperClient.CONFIG.minDelayMs, value -> HitSelectHelperClient.CONFIG.minDelayMs = value, " ms");
        addSlider(sliderX, firstY + step, sliderWidth, "Max delay", "Upper end of the helper delay range.", 0, 500, () -> HitSelectHelperClient.CONFIG.maxDelayMs, value -> HitSelectHelperClient.CONFIG.maxDelayMs = value, " ms");
        addSlider(sliderX, firstY + step * 2, sliderWidth, "Sprint reset", "How long the sprint reset lasts.", 0, 250, () -> HitSelectHelperClient.CONFIG.sprintResetMs, value -> HitSelectHelperClient.CONFIG.sprintResetMs = value, " ms");
        addSlider(sliderX, firstY + step * 3, sliderWidth, "CPS limit", "Maximum helper attack rhythm when CPS Rhythm is enabled.", 1, 20, () -> HitSelectHelperClient.CONFIG.targetCps, value -> HitSelectHelperClient.CONFIG.targetCps = value, " CPS");
        addSlider(sliderX, firstY + step * 4, sliderWidth, "Strafe interval", "Neutral interval applied to direct A/D direction changes.", 0, 150, () -> HitSelectHelperClient.CONFIG.strafeSmoothingMs, value -> HitSelectHelperClient.CONFIG.strafeSmoothingMs = value, " ms");
        addSlider(sliderX, firstY + step * 5, sliderWidth, "Queue window", "Maximum time a queued manual attack remains valid.", 50, 1_500, () -> HitSelectHelperClient.CONFIG.queueWindowMs, value -> HitSelectHelperClient.CONFIG.queueWindowMs = value, " ms");
        addSlider(sliderX, firstY + step * 6, sliderWidth, "FPS threshold", "Local FPS threshold for nonessential-work throttling.", 15, 120, () -> HitSelectHelperClient.CONFIG.fpsThreshold, value -> HitSelectHelperClient.CONFIG.fpsThreshold = value, " FPS");

        addRenderableWidget(Button.builder(Component.translatable("screen.hitselect_helper.combat"), button -> minecraft.setScreen(new SettingsScreen(parent)))
                .bounds((width - 190) / 2, firstY + step * 7 + 2, 190, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds((width - 150) / 2, height - 30, 150, 20)
                .build());
    }

    private void addSlider(int x, int y, int sliderWidth, String name, String description, int min, int max, IntSupplier getter, IntConsumer setter, String suffix) {
        addRenderableWidget(new IntSlider(x, y, sliderWidth, name, description, min, max, getter, setter, suffix));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private static final class IntSlider extends AbstractSliderButton {
        private final String name;
        private final String suffix;
        private final int min;
        private final int max;
        private final IntConsumer setter;

        private IntSlider(int x, int y, int width, String name, String description, int min, int max, IntSupplier getter, IntConsumer setter, String suffix) {
            super(x, y, width, 20, Component.empty(), (getter.getAsInt() - min) / (double) (max - min));
            this.name = name;
            this.suffix = suffix;
            this.min = min;
            this.max = max;
            this.setter = setter;
            setTooltip(Tooltip.create(Component.literal(description)));
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(name + ": " + valueFromSlider() + suffix));
        }

        @Override
        protected void applyValue() {
            setter.accept(valueFromSlider());
            HitSelectHelperClient.saveConfig();
        }

        private int valueFromSlider() {
            return min + (int) Math.round(value * (max - min));
        }
    }
}
