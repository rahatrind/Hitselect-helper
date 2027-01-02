package dev.rahatrind.hitselecthelper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PvpHelper implements ClientModInitializer {
    static final Logger LOGGER = LoggerFactory.getLogger("PvP Helper");
    static final PvpHelperConfig CONFIG = loadConfigSafely();

    @Override
    public void onInitializeClient() {
        PvpHelperScreens.register();
        AttackEntityCallback.EVENT.register((player, world, hand, target, hitResult) -> {
            if (player == MinecraftClient.getInstance().player && world == MinecraftClient.getInstance().world) {
                PvpHelperMonitor.onManualAttack();
            }
            return net.minecraft.util.ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(PvpHelperMonitor::onEndTick);
        if (CONFIG.enabled(HelperFeature.COMPATIBILITY)) {
            logCompatibilityMods();
        }
    }

    static void saveConfig() {
        try {
            CONFIG.normalize();
            ConfigStore.saveAsync(CONFIG);
        } catch (RuntimeException exception) {
            LOGGER.error("Could not save PvP Helper settings.", exception);
        }
    }

    private static PvpHelperConfig loadConfigSafely() {
        try {
            PvpHelperConfig config = ConfigStore.load();
            config.normalize();
            return config;
        } catch (RuntimeException exception) {
            LOGGER.error("Could not load PvP Helper settings; using defaults.", exception);
            PvpHelperConfig defaults = new PvpHelperConfig();
            ConfigStore.saveAsync(defaults);
            return defaults;
        }
    }

    private static void logCompatibilityMods() {
        try {
            String[] performanceMods = {
                    "sodium", "lithium", "ferritecore", "iris", "immediatelyfast", "entityculling", "modmenu"
            };
            for (String modId : performanceMods) {
                if (FabricLoader.getInstance().isModLoaded(modId)) {
                    LOGGER.debug("Detected optional compatible mod: {}", modId);
                }
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Optional performance-mod detection failed.", exception);
        }
    }
}
