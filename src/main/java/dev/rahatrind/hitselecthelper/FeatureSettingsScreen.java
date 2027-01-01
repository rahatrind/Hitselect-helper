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
    private static final Feature[] AUTO_FIGHT_FEATURES = {
            Feature.KIT_DETECTOR, Feature.SWORD_ASSIST, Feature.MACE_ASSIST,
            Feature.CRIT_SELECTOR, Feature.WEB_ASSIST, Feature.FINISHER_ASSIST,
            Feature.CLUTCH_ASSIST, Feature.WIND_CHARGE_SWAP, Feature.RETREAT_ASSIST,
            Feature.TACTICAL_ADVISOR, Feature.AIM_CUE
    };

    private final Screen parent;
    private final boolean uhc;
    private final boolean autoFight;
    private final Feature[] features;

    FeatureSettingsScreen(Screen parent, boolean uhc) {
        this(parent, uhc, false);
    }

    FeatureSettingsScreen(Screen parent, boolean uhc, boolean autoFight) {
        super(Component.literal(autoFight ? "Auto-Fight & Kits" : uhc ? "UHC Settings" : "PvP Core Settings"));
        this.parent = parent;
        this.uhc = uhc;
        this.autoFight = autoFight;
        this.features = autoFight ? AUTO_FIGHT_FEATURES : uhc ? UHC_FEATURES : CORE_FEATURES;
    }

    @Override
    protected void init() {
        int center = width / 2;
        HitSelectConfig config = HitSelectHelperClient.CONFIG;
        if (autoFight) {
            addRenderableWidget(Button.builder(autoFightMasterText(), button -> {
                config.autoFightMasterEnabled = !config.autoFightMasterEnabled;
                button.setMessage(autoFightMasterText());
                HitSelectHelperClient.saveConfig();
            }).bounds(center - 175, 28, 350, 22)
                    .tooltip(Tooltip.create(Component.literal("Master switch for all Auto-Fight & Kits assists.")))
                    .build());
            addRenderableWidget(Button.builder(presetText(), button -> applyPreset(button, false))
                    .bounds(center - 175, 52, 350, 22)
                    .tooltip(Tooltip.create(Component.literal("Cycles MANUAL/AUTO/SMART for enabled features on this page.")))
                    .build());
            addRenderableWidget(Button.builder(kitProfileText(), button -> {
                config.kitProfile = config.kitProfile.next();
                button.setMessage(kitProfileText());
                HitSelectHelperClient.saveConfig();
            }).bounds(center - 175, 76, 258, 22)
                    .tooltip(Tooltip.create(Component.literal("Select a profile or leave CUSTOM to use kit detection.")))
                    .build());
            addRenderableWidget(Button.builder(Component.literal("Tuning"), button ->
                            minecraft.setScreen(new AutoFightTuningScreen(this)))
                    .bounds(center + 90, 76, 85, 22).build());

            int columns = 2;
            int gap = 10;
            int cellWidth = Math.min(400, (width - 32 - gap) / columns);
            int totalWidth = cellWidth * columns + gap;
            int left = (width - totalWidth) / 2;
            int top = 101;
            int rowHeight = 24;
            int rows = (features.length + columns - 1) / columns;
            for (int i = 0; i < features.length; i++) {
                int column = i / rows;
                int row = i % rows;
                int x = left + column * (cellWidth + gap);
                int y = top + row * rowHeight;
                int buttonWidth = (cellWidth - 5) / 2;
                addFeatureRow(features[i], x, y, buttonWidth, cellWidth - buttonWidth - 5);
            }
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                    .bounds(center - 75, height - 28, 150, 20).build());
            return;
        }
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

        int firstY = uhc ? 80 : 52;
        if (uhc) {
            int gap = 8;
            int cellWidth = (width - 32 - gap) / 2;
            int left = (width - (cellWidth * 2 + gap)) / 2;
            int rowHeight = 28;
            for (int i = 0; i < features.length; i++) {
                int column = i / 4;
                int row = i % 4;
                int x = left + column * (cellWidth + gap);
                int toggleWidth = (cellWidth - 5) / 2;
                addFeatureRow(features[i], x, firstY + row * rowHeight, toggleWidth,
                        cellWidth - toggleWidth - 5);
            }
            addRenderableWidget(Button.builder(Component.literal("UHC tuning"), button ->
                            minecraft.setScreen(new UhcTuningScreen(this)))
                    .bounds(center - 95, height - 52, 190, 20).build());
        } else {
            int gap = 8;
            int cellWidth = (width - 32 - gap) / 2;
            int groupX = (width - (cellWidth * 2 + gap)) / 2;
            int rowHeight = 23;
            for (int i = 0; i < features.length; i++) {
                int column = i / 8;
                int row = i % 8;
                int x = groupX + column * (cellWidth + gap);
                int toggleWidth = (cellWidth - 5) / 2;
                addFeatureRow(features[i], x, firstY + row * rowHeight, toggleWidth,
                        cellWidth - toggleWidth - 5);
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
        }).bounds(x, y, toggleWidth, 22)
                .tooltip(Tooltip.create(Component.literal(featureTooltip(feature))))
                .build());

        addRenderableWidget(Button.builder(modeText(feature), button -> {
            config.setExecutionMode(feature, config.executionMode(feature).next());
            button.setMessage(modeText(feature));
            HitSelectHelperClient.saveConfig();
        }).bounds(x + toggleWidth + 5, y, modeWidth, 22)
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

    private static Component autoFightMasterText() {
        return Component.literal("Auto-Fight master: "
                + (HitSelectHelperClient.CONFIG.autoFightMasterEnabled ? "ON" : "OFF"));
    }

    private static Component kitProfileText() {
        return Component.literal("Kit profile: " + HitSelectHelperClient.CONFIG.kitProfile.name());
    }

    private static String featureTooltip(Feature feature) {
        return switch (feature) {
            case KIT_DETECTOR -> "MANUAL uses your selected profile; AUTO detects hotbar kit changes; SMART adapts when the kit changes and local FPS is stable.";
            case SWORD_ASSIST -> "Audio-only cue when a player is targeted, a sword is held, and attack cooldown is ready. Never attacks.";
            case MACE_ASSIST -> "Selects a mace (or axe against an actively blocking target) during a fall. Never attacks.";
            case CRIT_SELECTOR -> "Audio cue for a falling critical-hit window; it does not change jump or attack input.";
            case WEB_ASSIST -> "Selects a hotbar cobweb when a nearby player is targeted. You place it manually.";
            case FINISHER_ASSIST -> "Sound-only alert when the targeted living entity is below the HP threshold.";
            case CLUTCH_ASSIST -> "Suggests water, powder snow, hay, or cobweb by selecting an available hotbar item while falling.";
            case WIND_CHARGE_SWAP -> "Selects a wind charge during a fast fall. Use it manually; ceiling clearance is not inferred.";
            case RETREAT_ASSIST -> "Suggests a golden apple, pearl, or cobweb at low health. It does not use or place items.";
            case TACTICAL_ADVISOR -> "Local rule-based sound cues for nearby danger and safe attack timing; no cloud or external AI service.";
            case AIM_CUE -> "Plays a short sound when your crosshair is on a nearby player. Never moves your view or attacks.";
            default -> feature.label + " on/off.";
        };
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
