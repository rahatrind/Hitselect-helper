package dev.rahatrind.hitselecthelper;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.Tooltip;

import java.util.function.BooleanSupplier;

final class SettingsScreen extends Screen {
    private final Screen parent;

    SettingsScreen(Screen parent) {
        super(Component.translatable("screen.hitselect_helper.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int columnWidth = Math.min(190, (width - 32) / 2);
        int gap = 8;
        int leftX = (width - (columnWidth * 2 + gap)) / 2;
        int rightX = leftX + columnWidth + gap;
        int firstRowY = 58;

        addRenderableWidget(Button.builder(
                Component.translatable("screen.hitselect_helper.tuning"),
                button -> minecraft.setScreen(new TimingSettingsScreen(parent))
        ).bounds((width - 190) / 2, 32, 190, 20).build());

        addToggle(leftX, firstRowY, columnWidth, "HitSelect timing", "Uses hurt recovery and cooldown to cue or defer a manually initiated hit.", () -> HitSelectHelperClient.CONFIG.timingHelper, () -> HitSelectHelperClient.CONFIG.timingHelper = !HitSelectHelperClient.CONFIG.timingHelper);
        addToggle(rightX, firstRowY, columnWidth, "Players only", "Restricts hit timing and queued attacks to player targets.", () -> HitSelectHelperClient.CONFIG.playersOnly, () -> HitSelectHelperClient.CONFIG.playersOnly = !HitSelectHelperClient.CONFIG.playersOnly);

        addToggle(leftX, firstRowY + 25, columnWidth, "Cooldown sync", "Waits for a full 1.9+ attack cooldown before a queued attack.", () -> HitSelectHelperClient.CONFIG.cooldownSync, () -> HitSelectHelperClient.CONFIG.cooldownSync = !HitSelectHelperClient.CONFIG.cooldownSync);
        addToggle(rightX, firstRowY + 25, columnWidth, "Input queue", "Keeps one manual entity attack briefly while timing conditions recover.", () -> HitSelectHelperClient.CONFIG.inputQueuing, () -> HitSelectHelperClient.CONFIG.inputQueuing = !HitSelectHelperClient.CONFIG.inputQueuing);

        addToggle(leftX, firstRowY + 50, columnWidth, "Hit-stop guard", "Drops clicks during your hurt frames unless queuing or PAUSE is active.", () -> HitSelectHelperClient.CONFIG.hitStop, () -> HitSelectHelperClient.CONFIG.hitStop = !HitSelectHelperClient.CONFIG.hitStop);
        addToggle(rightX, firstRowY + 50, columnWidth, "Hotbar return", "Returns to the prior slot after eating or drinking from the hotbar.", () -> HitSelectHelperClient.CONFIG.smartHotbarReturn, () -> HitSelectHelperClient.CONFIG.smartHotbarReturn = !HitSelectHelperClient.CONFIG.smartHotbarReturn);

        addToggle(leftX, firstRowY + 75, columnWidth, "Auto W-tap helper", "Briefly resets sprint after an attack, then restores it if forward is still held.", () -> HitSelectHelperClient.CONFIG.autoWTap, () -> HitSelectHelperClient.CONFIG.autoWTap = !HitSelectHelperClient.CONFIG.autoWTap);
        addToggle(rightX, firstRowY + 75, columnWidth, "Auto-optimization", "Throttles nonessential checks when local FPS or client tick timing drops.", () -> HitSelectHelperClient.CONFIG.autoOptimization, () -> HitSelectHelperClient.CONFIG.autoOptimization = !HitSelectHelperClient.CONFIG.autoOptimization);

        addToggle(leftX, firstRowY + 100, columnWidth, "Strafe smoothing", "Adds a short neutral interval when switching directly between A and D.", () -> HitSelectHelperClient.CONFIG.strafeSmoothing, () -> HitSelectHelperClient.CONFIG.strafeSmoothing = !HitSelectHelperClient.CONFIG.strafeSmoothing);
        addToggle(rightX, firstRowY + 100, columnWidth, "CPS rhythm", "Applies a configurable minimum interval between helper-generated attacks.", () -> HitSelectHelperClient.CONFIG.cpsRhythm, () -> HitSelectHelperClient.CONFIG.cpsRhythm = !HitSelectHelperClient.CONFIG.cpsRhythm);

        addRenderableWidget(Button.builder(modeText(), button -> {
            HitSelectHelperClient.CONFIG.mode = switch (HitSelectHelperClient.CONFIG.mode) {
                case PAUSE -> HitSelectMode.BURST;
                case BURST -> HitSelectMode.MANUAL_HELPER;
                case MANUAL_HELPER -> HitSelectMode.PAUSE;
            };
            button.setMessage(modeText());
            HitSelectHelperClient.saveConfig();
        }).bounds((width - 250) / 2, firstRowY + 133, 250, 20)
                .tooltip(Tooltip.create(Component.literal("PAUSE defers a queued click; BURST allows two follow-up attacks; MANUAL_HELPER only tracks and cues.")))
                .build());

        addRenderableWidget(Button.builder(masterText(), button -> {
            HitSelectHelperClient.CONFIG.masterEnabled = !HitSelectHelperClient.CONFIG.masterEnabled;
            button.setMessage(masterText());
            HitSelectHelperClient.saveConfig();
            if (!HitSelectHelperClient.CONFIG.masterEnabled) {
                HitSelectEngine.onPanicDisabled(minecraft);
            }
        }).bounds((width - 250) / 2, firstRowY + 158, 250, 20)
                .tooltip(Tooltip.create(Component.literal("Master panic switch. H toggles this setting at any time.")))
                .build());

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds((width - 150) / 2, height - 30, 150, 20)
                .build());
    }

    private void addToggle(int x, int y, int buttonWidth, String name, String description, BooleanSupplier getter, Runnable toggle) {
        addRenderableWidget(Button.builder(toggleText(name, getter.getAsBoolean()), button -> {
            toggle.run();
            button.setMessage(toggleText(name, getter.getAsBoolean()));
            HitSelectHelperClient.saveConfig();
        }).bounds(x, y, buttonWidth, 21)
                .tooltip(Tooltip.create(Component.literal(description)))
                .build());
    }

    private static Component toggleText(String name, boolean enabled) {
        return Component.literal(name + ": " + (enabled ? "ON" : "OFF"));
    }

    private static Component modeText() {
        return Component.literal("HitSelect mode: " + HitSelectHelperClient.CONFIG.mode.name());
    }

    private static Component masterText() {
        return Component.literal("Master features: " + (HitSelectHelperClient.CONFIG.masterEnabled ? "ON" : "OFF"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
