package dev.rahatrind.hitselecthelper;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class FeatureSettingsScreen extends Screen {
    private static final Feature[] CORE_FEATURES = {
            Feature.TIMING_HELPER, Feature.COOLDOWN_SYNC, Feature.HIT_STOP, Feature.AUTO_WTAP,
            Feature.STRAFE_SMOOTHING, Feature.HOTBAR_RETURN, Feature.INPUT_QUEUING, Feature.AUTO_OPTIMIZATION,
            Feature.CPS_RHYTHM, Feature.PLAYERS_ONLY, Feature.JUMP_RESET, Feature.SHIELD_CUE,
            Feature.SHIELD_HELPER, Feature.COMBO_LIMITER, Feature.PING_COMPENSATION, Feature.CRIT_TIMING
    };
    private static final Feature[] UHC_FEATURES = {
            Feature.AUTO_DRAIN, Feature.MLG, Feature.AUTO_LAVA, Feature.TRAP_ESCAPE,
            Feature.SMART_HEALING, Feature.AUTO_EXTINGUISH, Feature.PROJECTILE_SWAP, Feature.DURABILITY_CUE
    };

    private final Screen parent;
    private final boolean uhc;
    private final Feature[] features;

    FeatureSettingsScreen(Screen parent, boolean uhc) {
        super(Component.literal(uhc ? "UHC Settings" : "PvP Core Settings"));
        this.parent = parent;
        this.uhc = uhc;
        this.features = uhc ? UHC_FEATURES : CORE_FEATURES;
    }

    @Override
    protected void init() {
        int center = width / 2;
        HitSelectConfig config = HitSelectHelperClient.CONFIG;
        if (uhc) {
            addRenderableWidget(Button.builder(uhcMasterText(), button -> {
                config.uhcMasterEnabled = !config.uhcMasterEnabled;
                button.setMessage(uhcMasterText());
                HitSelectHelperClient.saveConfig();
            }).bounds(center - 145, 28, 290, 20)
                    .tooltip(Tooltip.create(Component.literal("Enables or disables every UHC helper.")))
                    .build());
            addRenderableWidget(Button.builder(presetText(), button -> applyPreset(button, true))
                    .bounds(center - 145, 52, 290, 20)
                    .tooltip(Tooltip.create(Component.literal("Cycles the global preset for enabled UHC features.")))
                    .build());
        } else {
            addRenderableWidget(Button.builder(presetText(), button -> applyPreset(button, false))
                    .bounds(center - 145, 28, 290, 20)
                    .tooltip(Tooltip.create(Component.literal("Cycles the global preset for enabled PvP Core features.")))
                    .build());
        }

        int firstY = uhc ? 84 : 60;
        if (uhc) {
            int rowHeight = Math.min(28, (height - firstY - 84) / features.length);
            int toggleWidth = Math.min(205, width - 190);
            int modeWidth = Math.min(145, width - toggleWidth - 42);
            int x = (width - toggleWidth - modeWidth - 6) / 2;
            for (int i = 0; i < features.length; i++) {
                addFeatureRow(features[i], x, firstY + i * rowHeight, toggleWidth, modeWidth);
            }
            addRenderableWidget(Button.builder(Component.literal("UHC tuning"), button ->
                            minecraft.setScreen(new UhcTuningScreen(this)))
                    .bounds(center - 95, height - 52, 190, 20).build());
        } else {
            int columnWidth = Math.min(302, (width - 28) / 2);
            int gap = 8;
            int groupX = (width - (columnWidth * 2 + gap)) / 2;
            int rowHeight = Math.min(29, (height - firstY - 45) / 8);
            int toggleWidth = columnWidth - 105;
            for (int i = 0; i < features.length; i++) {
                int column = i / 8;
                int row = i % 8;
                addFeatureRow(features[i], groupX + column * (columnWidth + gap) + 4,
                        firstY + row * rowHeight, toggleWidth, 98);
            }
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(center - 75, height - 27, 150, 20).build());
    }

    private void addFeatureRow(Feature feature, int x, int y, int toggleWidth, int modeWidth) {
        HitSelectConfig config = HitSelectHelperClient.CONFIG;
        addRenderableWidget(Button.builder(enabledText(feature), button -> {
            config.setEnabled(feature, !config.isEnabled(feature));
            button.setMessage(enabledText(feature));
            HitSelectHelperClient.saveConfig();
        }).bounds(x, y, toggleWidth, 20)
                .tooltip(Tooltip.create(Component.literal(feature.label + " on/off.")))
                .build());

        addRenderableWidget(Button.builder(modeText(feature), button -> {
            config.setExecutionMode(feature, config.executionMode(feature).next());
            button.setMessage(modeText(feature));
            HitSelectHelperClient.saveConfig();
        }).bounds(x + toggleWidth + 5, y, modeWidth, 20)
                .tooltip(Tooltip.create(Component.literal("MANUAL: input only. AUTO: act on the basic trigger. SMART: require safer local context.")))
                .build());
    }

    private void applyPreset(Button button, boolean onlyUhc) {
        HitSelectConfig config = HitSelectHelperClient.CONFIG;
        config.globalExecutionMode = config.globalExecutionMode.next();
        for (Feature feature : features) {
            if (config.isEnabled(feature) && (!onlyUhc || feature.uhc)) {
                config.setExecutionMode(feature, config.globalExecutionMode);
            }
        }
        button.setMessage(presetText());
        HitSelectHelperClient.saveConfig();
    }

    private static Component enabledText(Feature feature) {
        return Component.literal(feature.label + ": " + (HitSelectHelperClient.CONFIG.isEnabled(feature) ? "ON" : "OFF"));
    }

    private static Component modeText(Feature feature) {
        return Component.literal("Mode: " + HitSelectHelperClient.CONFIG.executionMode(feature).name());
    }

    private static Component presetText() {
        return Component.literal("Global preset: " + HitSelectHelperClient.CONFIG.globalExecutionMode.name());
    }

    private static Component uhcMasterText() {
        return Component.literal("UHC master: " + (HitSelectHelperClient.CONFIG.uhcMasterEnabled ? "ON" : "OFF"));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
