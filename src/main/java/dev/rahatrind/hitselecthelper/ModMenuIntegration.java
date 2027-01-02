package dev.rahatrind.hitselecthelper;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            try {
                return new SettingsScreen(parent);
            } catch (RuntimeException exception) {
                PvpHelper.LOGGER.error("Could not open PvP Helper settings.", exception);
                return parent;
            }
        };
    }
}
