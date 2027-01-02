package dev.rahatrind.hitselecthelper;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

final class PvpHelperScreens {
    private PvpHelperScreens() {
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            try {
                if (screen instanceof InventoryScreen inventoryScreen) {
                    addInventoryButtons(client, inventoryScreen);
                } else if (screen instanceof HandledScreen<?> handledScreen
                        && (handledScreen instanceof GenericContainerScreen
                        || handledScreen instanceof ShulkerBoxScreen)) {
                    addContainerButtons(client, handledScreen);
                }
            } catch (RuntimeException exception) {
                PvpHelper.LOGGER.error("Could not add PvP Helper screen buttons.", exception);
            }
        });
    }

    private static void addInventoryButtons(MinecraftClient client, HandledScreen<?> screen) {
        if (!PvpHelper.CONFIG.enabled(HelperFeature.SCREEN_BUTTONS)) {
            return;
        }
        int x = screen.width / 2 + 91;
        int y = screen.height / 2 - 70;
        if (PvpHelper.CONFIG.enabled(HelperFeature.INVENTORY_SORT)) {
            Screens.getButtons(screen).add(button("Sort", x, y, 48,
                    () -> sort(client, 9, 36)));
        }
        Screens.getButtons(screen).add(button("⚙", x, y + 22, 24,
                () -> client.setScreen(new SettingsScreen(screen))));
    }

    private static void addContainerButtons(MinecraftClient client, HandledScreen<?> screen) {
        if (!PvpHelper.CONFIG.enabled(HelperFeature.SCREEN_BUTTONS)) {
            return;
        }
        int x = screen.width / 2 + 91;
        int y = screen.height / 2 - 38;
        ScreenHandler handler = client.player == null ? null : client.player.currentScreenHandler;
        if (handler == null) {
            return;
        }
        int containerSlots = handler.slots.size() - 36;
        if (containerSlots <= 0) {
            return;
        }
        if (PvpHelper.CONFIG.enabled(HelperFeature.CONTAINER_SORT)) {
            Screens.getButtons(screen).add(button("Sort", x, y, 50,
                    () -> sort(client, 0, containerSlots)));
            y += 20;
        }
        if (PvpHelper.CONFIG.enabled(HelperFeature.STACK_ITEMS)) {
            Screens.getButtons(screen).add(button("Stack", x, y, 50,
                    () -> quickMoveMatchingIntoContainer(client, containerSlots)));
            y += 20;
        }
        if (PvpHelper.CONFIG.enabled(HelperFeature.TAKE_ITEMS)) {
            Screens.getButtons(screen).add(button("Take", x, y, 50,
                    () -> quickMoveRange(client, 0, containerSlots, false)));
            y += 20;
        }
        if (PvpHelper.CONFIG.enabled(HelperFeature.DUMP_ITEMS)) {
            Screens.getButtons(screen).add(button("Dump", x, y, 50,
                    () -> quickMoveRange(client, containerSlots, handler.slots.size(), true)));
        }
    }

    private static ButtonWidget button(String label, int x, int y, int width, Runnable action) {
        return ButtonWidget.builder(Text.literal(label), button -> {
            try {
                action.run();
            } catch (RuntimeException exception) {
                PvpHelper.LOGGER.error("PvP Helper inventory action failed.", exception);
            }
        }).dimensions(x, y, width, 18).build();
    }

    private static void sort(MinecraftClient client, int start, int end) {
        if (!hasOpenPlayerWorldAndMenu(client) || !client.player.currentScreenHandler.getCursorStack().isEmpty()) {
            return;
        }
        ScreenHandler handler = client.player.currentScreenHandler;
        int limit = Math.min(end, handler.slots.size());
        for (int destination = start; destination < limit; destination++) {
            int best = destination;
            for (int candidate = destination + 1; candidate < limit; candidate++) {
                if (compareStacks(handler.getSlot(candidate).getStack(), handler.getSlot(best).getStack()) < 0) {
                    best = candidate;
                }
            }
            if (best != destination) {
                swapSlots(client, destination, best);
            }
        }
    }

    private static int compareStacks(net.minecraft.item.ItemStack left, net.minecraft.item.ItemStack right) {
        if (left.isEmpty()) {
            return right.isEmpty() ? 0 : 1;
        }
        if (right.isEmpty()) {
            return -1;
        }
        int byName = left.getName().getString().compareToIgnoreCase(right.getName().getString());
        return byName != 0 ? byName : Integer.compare(right.getCount(), left.getCount());
    }

    private static void swapSlots(MinecraftClient client, int first, int second) {
        if (first == second) {
            return;
        }
        click(client, first, SlotActionType.PICKUP);
        click(client, second, SlotActionType.PICKUP);
        click(client, first, SlotActionType.PICKUP);
    }

    private static void quickMoveMatchingIntoContainer(MinecraftClient client, int containerSlots) {
        if (!hasOpenPlayerWorldAndMenu(client)) {
            return;
        }
        ScreenHandler handler = client.player.currentScreenHandler;
        int playerEnd = Math.min(containerSlots + 36, handler.slots.size());
        for (int source = containerSlots; source < playerEnd; source++) {
            var sourceStack = handler.getSlot(source).getStack();
            if (sourceStack.isEmpty()) {
                continue;
            }
            boolean match = false;
            for (int destination = 0; destination < containerSlots; destination++) {
                var target = handler.getSlot(destination).getStack();
                if (!target.isEmpty() && target.getItem() == sourceStack.getItem()) {
                    match = true;
                    break;
                }
            }
            if (match) {
                click(client, source, SlotActionType.QUICK_MOVE);
            }
        }
    }

    private static void quickMoveRange(MinecraftClient client, int start, int end, boolean protectHotbar) {
        if (!hasOpenPlayerWorldAndMenu(client)) {
            return;
        }
        ScreenHandler handler = client.player.currentScreenHandler;
        int limit = Math.min(end, handler.slots.size());
        int hotbarStart = Math.max(start, limit - 9);
        for (int slot = start; slot < limit; slot++) {
            if (protectHotbar && PvpHelper.CONFIG.enabled(HelperFeature.PROTECTED_HOTBAR)
                    && slot >= hotbarStart && slot < limit
                    && (PvpHelper.CONFIG.protectedHotbarMask & (1 << (slot - hotbarStart))) != 0) {
                continue;
            }
            if (!handler.getSlot(slot).getStack().isEmpty()) {
                click(client, slot, SlotActionType.QUICK_MOVE);
            }
        }
    }

    private static void click(MinecraftClient client, int slot, SlotActionType action) {
        if (hasOpenPlayerWorldAndMenu(client)) {
            client.interactionManager.clickSlot(client.player.currentScreenHandler.syncId, slot, 0, action,
                    client.player);
        }
    }

    private static boolean hasOpenPlayerWorldAndMenu(MinecraftClient client) {
        return client.player != null && client.world != null && client.interactionManager != null;
    }
}
