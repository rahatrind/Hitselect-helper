package dev.rahatrind.hitselecthelper;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class AutoFightTuningScreen extends Screen {
    private final Screen parent;

    AutoFightTuningScreen(Screen parent) {
        super(Component.literal("Auto-Fight Assistance"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int sliderWidth = Math.min(360, width - 40);
        int x = (width - sliderWidth) / 2;
        addSlider(x, 65, "Finisher HP cue", "Sound cue threshold for a targeted player; does not attack.", 1, 20,
                HitSelectHelperClient.CONFIG.finisherHealth, " HP",
                value -> HitSelectHelperClient.CONFIG.finisherHealth = value);
        addSlider(x, 105, "Retreat HP", "Health threshold for a contextual hotbar suggestion.", 1, 20,
                HitSelectHelperClient.CONFIG.retreatHealth, " HP",
                value -> HitSelectHelperClient.CONFIG.retreatHealth = value);
        addRenderableWidget(Button.builder(Component.literal("Auto-Fight & Kits"), button ->
                        minecraft.setScreen(new FeatureSettingsScreen(parent, false, true)))
                .bounds(width / 2 - 105, 165, 210, 22).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(width / 2 - 75, height - 28, 150, 20).build());
    }

    private void addSlider(int x, int y, String name, String description, int min, int max, int current,
                           String suffix, java.util.function.IntConsumer setter) {
        addRenderableWidget(new IntSlider(x, y, Math.min(360, width - 40), name, description, min, max, current,
                suffix, setter));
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
        private final java.util.function.IntConsumer setter;

        private IntSlider(int x, int y, int width, String name, String description, int min, int max, int current,
                          String suffix, java.util.function.IntConsumer setter) {
            super(x, y, width, 20, Component.empty(),
                    (current - min) / (double) (max - min));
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
