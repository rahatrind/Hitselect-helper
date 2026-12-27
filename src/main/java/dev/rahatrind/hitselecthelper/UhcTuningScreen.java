package dev.rahatrind.hitselecthelper;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class UhcTuningScreen extends Screen {
    private final Screen parent;

    UhcTuningScreen(Screen parent) {
        super(Component.literal("UHC Tuning"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int sliderWidth = Math.min(320, width - 40);
        int x = (width - sliderWidth) / 2;
        addSlider(x, 55, "MLG fall threshold", "Fall distance before the MLG helper can activate.", 3, 40,
                HitSelectHelperClient.CONFIG.mlgFallDistance, " blocks", value -> HitSelectHelperClient.CONFIG.mlgFallDistance = value);
        addSlider(x, 90, "Healing health", "Health threshold for healing item selection.", 1, 20,
                HitSelectHelperClient.CONFIG.healingHealth, " HP", value -> HitSelectHelperClient.CONFIG.healingHealth = value);
        addSlider(x, 125, "Lava helper delay", "Minimum delay between lava helper attempts.", 0, 1_000,
                HitSelectHelperClient.CONFIG.lavaDelayMs, " ms", value -> HitSelectHelperClient.CONFIG.lavaDelayMs = value);
        addSlider(x, 160, "Durability warning", "Cue threshold for remaining item durability.", 5, 50,
                HitSelectHelperClient.CONFIG.durabilityPercent, "%", value -> HitSelectHelperClient.CONFIG.durabilityPercent = value);
        addRenderableWidget(Button.builder(Component.literal("UHC features"), button ->
                        minecraft.setScreen(new FeatureSettingsScreen(parent, true)))
                .bounds(width / 2 - 95, 205, 190, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 75, height - 28, 150, 20).build());
    }

    private void addSlider(int x, int y, String name, String description, int min, int max, int current, String suffix,
                           java.util.function.IntConsumer setter) {
        addRenderableWidget(new IntSlider(x, y, Math.min(320, width - 40), name, description, min, max, current, suffix, setter));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private static final class IntSlider extends AbstractSliderButton {
        private final String name;
        private final String description;
        private final String suffix;
        private final int min;
        private final int max;
        private final java.util.function.IntConsumer setter;

        private IntSlider(int x, int y, int width, String name, String description, int min, int max,
                          int current, String suffix, java.util.function.IntConsumer setter) {
            super(x, y, width, 20, Component.empty(), (current - min) / (double) (max - min));
            this.name = name;
            this.description = description;
            this.suffix = suffix;
            this.min = min;
            this.max = max;
            this.setter = setter;
            setTooltip(Tooltip.create(Component.literal(description)));
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(name + ": " + value() + suffix));
        }

        @Override
        protected void applyValue() {
            setter.accept(value());
            HitSelectHelperClient.saveConfig();
        }

        private int value() {
            return min + (int) Math.round(value * (max - min));
        }
    }
}
