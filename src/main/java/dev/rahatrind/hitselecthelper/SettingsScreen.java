package dev.rahatrind.hitselecthelper;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

final class SettingsScreen extends Screen {
    private static final List<HelperFeature> FIRST_PAGE = List.of(
            HelperFeature.SCREEN_BUTTONS, HelperFeature.INVENTORY_SORT, HelperFeature.CONTAINER_SORT,
            HelperFeature.STACK_ITEMS, HelperFeature.TAKE_ITEMS, HelperFeature.DUMP_ITEMS,
            HelperFeature.PROTECTED_HOTBAR);
    private static final List<HelperFeature> SECOND_PAGE = List.of(
            HelperFeature.COMBAT_CUES, HelperFeature.SURVIVAL_TIPS, HelperFeature.DUEL_SUMMARY,
            HelperFeature.AUTO_TUNE, HelperFeature.AI_RECOMMENDATIONS, HelperFeature.COMPATIBILITY);

    private final Screen parent;
    private int page;

    SettingsScreen(Screen parent) {
        super(Text.literal("PvP Helper Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        addDrawableChild(ButtonWidget.builder(presetText(), button -> {
            PvpHelperConfig config = PvpHelper.CONFIG;
            config.preset = config.preset.next();
            if (config.enabled(HelperFeature.AUTO_TUNE)) {
                PvpHelperMonitor.applyPreset(config.preset);
            }
            button.setMessage(presetText());
            PvpHelper.saveConfig();
        }).dimensions(center - 155, 24, 310, 20).build());
        if (page == 0) {
            addDrawableChild(ButtonWidget.builder(protectedSlotsText(), button -> {
                int selected = PvpHelper.CONFIG.protectedSlotCursor;
                PvpHelper.CONFIG.protectedHotbarMask ^= 1 << selected;
                PvpHelper.CONFIG.protectedSlotCursor = (selected + 1) % 9;
                button.setMessage(protectedSlotsText());
                PvpHelper.saveConfig();
            }).dimensions(center - 155, 48, 310, 18).build());
        } else {
            addDrawableChild(ButtonWidget.builder(Text.literal("Low durability alert: "
                    + PvpHelper.CONFIG.lowDurabilityPercent + "%"), button -> {
                PvpHelper.CONFIG.lowDurabilityPercent = PvpHelper.CONFIG.lowDurabilityPercent >= 60
                        ? 5 : PvpHelper.CONFIG.lowDurabilityPercent + 5;
                button.setMessage(Text.literal("Low durability alert: "
                        + PvpHelper.CONFIG.lowDurabilityPercent + "%"));
                PvpHelper.saveConfig();
            }).dimensions(center - 155, 24, 152, 20)
                    .tooltip(Tooltip.of(Text.literal("Cycle the threshold for the post-fight low-durability tip.")))
                    .build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Low stock alert: "
                    + PvpHelper.CONFIG.lowStockThreshold), button -> {
                PvpHelper.CONFIG.lowStockThreshold = PvpHelper.CONFIG.lowStockThreshold >= 32
                        ? 1 : PvpHelper.CONFIG.lowStockThreshold + 1;
                button.setMessage(Text.literal("Low stock alert: " + PvpHelper.CONFIG.lowStockThreshold));
                PvpHelper.saveConfig();
            }).dimensions(center + 3, 24, 152, 20)
                    .tooltip(Tooltip.of(Text.literal("Reserved threshold for future stock recommendations.")))
                    .build());
        }

        List<HelperFeature> features = page == 0 ? FIRST_PAGE : SECOND_PAGE;
        int columns = 2;
        int rows = (features.size() + 1) / columns;
        int rowHeight = Math.min(24, Math.max(17, (height - 100) / rows));
        int buttonWidth = Math.min(205, (width - 28) / columns - 5);
        int left = center - buttonWidth - 3;
        int top = page == 0 ? 73 : 55;
        for (int i = 0; i < features.size(); i++) {
            HelperFeature feature = features.get(i);
            int column = i / rows;
            int row = i % rows;
            int x = left + column * (buttonWidth + 6);
            int y = top + row * rowHeight;
            addDrawableChild(ButtonWidget.builder(featureText(feature), button -> {
                boolean enabled = !PvpHelper.CONFIG.enabled(feature);
                PvpHelper.CONFIG.setEnabled(feature, enabled);
                button.setMessage(featureText(feature));
                PvpHelper.saveConfig();
            }).dimensions(x, y, buttonWidth, 20)
                    .tooltip(Tooltip.of(Text.literal(description(feature)))).build());
        }

        int footerY = height - 28;
        addDrawableChild(ButtonWidget.builder(Text.literal(page == 0 ? "More settings >" : "< Back"), button -> {
            page = 1 - page;
            clearAndInit();
        }).dimensions(center - 112, footerY, 105, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
                .dimensions(center + 7, footerY, 105, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer,
                Text.literal(page == 0 ? "Inventory & container tools" : "Feedback & compatibility"),
                width / 2, page == 0 ? 68 : 44, 0xAAAAAA);
        super.render(context, mouseX, mouseY, delta);
    }

    private static Text featureText(HelperFeature feature) {
        return Text.literal(feature.label + ": "
                + (PvpHelper.CONFIG.enabled(feature) ? "ON" : "OFF"));
    }

    private static Text presetText() {
        return Text.literal("Profile preset: " + PvpHelper.CONFIG.preset.name());
    }

    private static Text protectedSlotsText() {
        int slot = PvpHelper.CONFIG.protectedSlotCursor;
        boolean protectedSlot = (PvpHelper.CONFIG.protectedHotbarMask & (1 << slot)) != 0;
        return Text.literal("Toggle protected hotbar slot " + (slot + 1) + ": "
                + (protectedSlot ? "ON" : "OFF"));
    }

    private static String description(HelperFeature feature) {
        return switch (feature) {
            case SCREEN_BUTTONS -> "Show small buttons on supported inventory and container screens.";
            case INVENTORY_SORT -> "Sorts only the main inventory when you click the inventory Sort button.";
            case CONTAINER_SORT -> "Sorts container slots only after you click its Sort button.";
            case STACK_ITEMS -> "Moves matching item types into an open container on explicit button press.";
            case TAKE_ITEMS -> "Quick-moves container contents into your inventory on explicit button press.";
            case DUMP_ITEMS -> "Deposits inventory items; protected hotbar slots are skipped.";
            case PROTECTED_HOTBAR -> "Use the gear settings to choose which hotbar positions Dump must preserve.";
            case COMBAT_CUES -> "Optional low-frequency sound feedback; no camera or input changes.";
            case SURVIVAL_TIPS -> "Local chat tips are sent only after combat activity has been idle.";
            case DUEL_SUMMARY -> "Prints a local summary after observed manual attack activity ends.";
            case AUTO_TUNE -> "Updates only the saved profile label from hotbar item types; never changes slots.";
            case AI_RECOMMENDATIONS -> "Enables local rules-based suggestions; no network service or model is used.";
            case COMPATIBILITY -> "Detects known performance mods and reports them in the log only.";
        };
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(parent);
        }
    }
}
