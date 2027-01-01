package dev.rahatrind.hitselecthelper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

public final class HitSelectHelperClient implements ClientModInitializer {
    static final HitSelectConfig CONFIG = ConfigStore.load();
    private static KeyMapping settingsKey;
    private static KeyMapping panicKey;
    private static KeyMapping uhcActionKey;
    private static KeyMapping autoFightActionKey;

    @Override
    public void onInitializeClient() {
        settingsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.hitselect_helper.settings",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyMapping.Category.MISC
        ));
        panicKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.hitselect_helper.panic",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                KeyMapping.Category.MISC
        ));
        uhcActionKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.hitselect_helper.uhc_action",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                KeyMapping.Category.MISC
        ));
        autoFightActionKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.hitselect_helper.autofight_action",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                KeyMapping.Category.MISC
        ));

        ClientTickEvents.START_CLIENT_TICK.register(HitSelectEngine::onStartTick);
        ClientTickEvents.END_CLIENT_TICK.register(HitSelectHelperClient::onEndTick);
        AttackEntityCallback.EVENT.register(HitSelectEngine::onAttack);
    }

    static void saveConfig() {
        CONFIG.normalize();
        ConfigStore.saveAsync(CONFIG);
    }

    private static void onEndTick(Minecraft client) {
        while (panicKey.consumeClick()) {
            CONFIG.masterEnabled = !CONFIG.masterEnabled;
            saveConfig();
            if (!CONFIG.masterEnabled) {
                HitSelectEngine.onPanicDisabled(client);
            }
        }

        while (settingsKey.consumeClick()) {
            if (client.screen == null) {
                Screen parent = null;
                client.setScreen(new SettingsScreen(parent));
            }
        }

        boolean manualUhcAction = false;
        boolean manualAutoFightAction = false;
        while (uhcActionKey.consumeClick()) {
            manualUhcAction = true;
        }
        while (autoFightActionKey.consumeClick()) {
            manualAutoFightAction = true;
        }
        HitSelectEngine.onEndTick(client, manualUhcAction, manualAutoFightAction);
    }
}
