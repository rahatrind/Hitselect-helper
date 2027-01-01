package dev.rahatrind.hitselecthelper;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class SettingsScreen extends Screen {
    private final Screen parent;

    SettingsScreen(Screen parent) {
        super(Component.translatable("screen.hitselect_helper.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        addRenderableWidget(Button.builder(presetText(), button -> {
            HitSelectConfig config = HitSelectHelperClient.CONFIG;
            config.globalExecutionMode = config.globalExecutionMode.next();
            for (Feature feature : Feature.values()) {
                if (config.isEnabled(feature)) {
                    config.setExecutionMode(feature, config.globalExecutionMode);
                }
            }
            button.setMessage(presetText());
            HitSelectHelperClient.saveConfig();
        }).bounds(center - 170, 38, 340, 22)
                .tooltip(Tooltip.create(Component.literal("Cycles the global preset and applies it to enabled features.")))
                .build());

        addRenderableWidget(Button.builder(masterText(), button -> {
            HitSelectHelperClient.CONFIG.masterEnabled = !HitSelectHelperClient.CONFIG.masterEnabled;
            button.setMessage(masterText());
            HitSelectHelperClient.saveConfig();
            if (!HitSelectHelperClient.CONFIG.masterEnabled) {
                HitSelectEngine.onPanicDisabled(minecraft);
            }
        }).bounds(center - 160, 66, 320, 22)
                .tooltip(Tooltip.create(Component.literal("Master panic switch. H toggles all features.")))
                .build());

        addRenderableWidget(Button.builder(Component.literal("PvP Core settings"), button ->
                minecraft.setScreen(new FeatureSettingsScreen(this, false)))
                .bounds(center - 145, 108, 290, 25).build());
        addRenderableWidget(Button.builder(Component.literal("UHC settings"), button ->
                minecraft.setScreen(new FeatureSettingsScreen(this, true)))
                .bounds(center - 145, 140, 290, 25).build());
        addRenderableWidget(Button.builder(Component.literal("Auto-Fight & Kits"), button ->
                minecraft.setScreen(new FeatureSettingsScreen(this, false, true)))
                .bounds(center - 145, 172, 290, 25).tooltip(Tooltip.create(
                        Component.literal("Kit detection, timing cues, and contextual quick-slot assists."))).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.hitselect_helper.tuning"), button ->
                minecraft.setScreen(new TimingSettingsScreen(this)))
                .bounds(center - 145, 204, 290, 25).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(center - 75, height - 30, 150, 20).build());
    }

    private static Component presetText() {
        return Component.literal("Global preset: " + HitSelectHelperClient.CONFIG.globalExecutionMode.name());
    }

    private static Component masterText() {
        return Component.literal("Master features: " + (HitSelectHelperClient.CONFIG.masterEnabled ? "ON" : "OFF"));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
