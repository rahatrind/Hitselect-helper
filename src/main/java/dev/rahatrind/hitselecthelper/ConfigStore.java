package dev.rahatrind.hitselecthelper;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

final class ConfigStore {
    private static final Logger LOGGER = LoggerFactory.getLogger("PvP Helper");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("pvp_helper.json");
    private static final Path TEMP_PATH = CONFIG_PATH.resolveSibling("pvp_helper.json.tmp");
    private static final Object SAVE_LOCK = new Object();
    private static final ScheduledExecutorService SAVE_EXECUTOR = createExecutor();
    private static ScheduledFuture<?> pendingSave;

    private ConfigStore() {
    }

    static PvpHelperConfig load() {
        if (!Files.exists(CONFIG_PATH)) {
            return new PvpHelperConfig();
        }

        try {
            PvpHelperConfig config = GSON.fromJson(Files.readString(CONFIG_PATH), PvpHelperConfig.class);
            if (config == null) {
                return new PvpHelperConfig();
            }
            config.normalize();
            return config;
        } catch (IOException | JsonParseException exception) {
            LOGGER.error("Could not read pvp_helper.json; using default settings.", exception);
            PvpHelperConfig defaults = new PvpHelperConfig();
            saveAsync(defaults);
            return defaults;
        }
    }

    static void saveAsync(PvpHelperConfig config) {
        PvpHelperConfig snapshot = config.copy();
        synchronized (SAVE_LOCK) {
            if (pendingSave != null) {
                pendingSave.cancel(false);
            }
            pendingSave = SAVE_EXECUTOR.schedule(() -> write(snapshot), 75, TimeUnit.MILLISECONDS);
        }
    }

    private static void write(PvpHelperConfig config) {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(TEMP_PATH, GSON.toJson(config));
            try {
                Files.move(TEMP_PATH, CONFIG_PATH, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(TEMP_PATH, CONFIG_PATH, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            LOGGER.error("Could not save pvp_helper.json.", exception);
        }
    }

    private static ScheduledExecutorService createExecutor() {
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "hitselect-helper-config");
            thread.setDaemon(true);
            return thread;
        };
        return Executors.newSingleThreadScheduledExecutor(factory);
    }
}
